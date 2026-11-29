package com.posely.data.monetization.data

import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.posely.core.error.NetworkException
import com.posely.data.monetization.domain.model.PaywallPlan
import com.posely.data.monetization.domain.model.PlanPeriod
import com.posely.data.monetization.domain.model.PurchaseOutcome
import com.posely.data.monetization.domain.port.CurrentActivityProvider
import com.posely.data.monetization.domain.repository.BillingRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Play Billing 9 for the Pro subscription.
 *
 * Production note: purchases are trusted on device here. Before scaling,
 * verify purchase tokens on a backend (Play Developer API) as Google advises.
 */
@Single(binds = [BillingRepository::class])
internal class PlayBillingRepository(
    context: Context,
    private val remoteConfig: RemoteConfigSource,
    private val premiumCache: PremiumCache,
    private val activityProvider: CurrentActivityProvider,
) : BillingRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()
    private var pendingPurchase: CompletableDeferred<PurchaseOutcome>? = null

    private val listener = PurchasesUpdatedListener { result, purchases -> onPurchasesUpdated(result, purchases) }

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(listener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            // Show the last known status instantly, then confirm with Play.
            _isPremium.value = premiumCache.read()
            try {
                refreshPurchases()
            } catch (_: NetworkException) {
                // Silent background check: Play unreachable, the cached status stays until next launch.
            }
        }
    }

    override suspend fun getPlans(): List<PaywallPlan> {
        val details = queryProduct(remoteConfig.config.value.subscriptionProductId) ?: return emptyList()
        return details.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
            val phases = offer.pricingPhases.pricingPhaseList
            val recurring = phases.lastOrNull() ?: return@mapNotNull null
            PaywallPlan(
                productId = details.productId,
                basePlanId = offer.basePlanId,
                offerToken = offer.offerToken,
                formattedPrice = recurring.formattedPrice,
                period = periodOf(recurring.billingPeriod),
                freeTrialPeriod = phases.firstOrNull { it.priceAmountMicros == 0L }?.billingPeriod,
            )
        }
            // One card per base plan: prefer the offer with a free trial.
            .groupBy { it.basePlanId }
            .map { (_, offers) -> offers.firstOrNull { it.freeTrialPeriod != null } ?: offers.first() }
            .sortedBy { it.period.ordinal }
    }

    override suspend fun purchase(plan: PaywallPlan): PurchaseOutcome {
        val activity = activityProvider.currentActivity() ?: throw NetworkException.Unknown()
        val details = queryProduct(plan.productId) ?: throw NetworkException.Unknown()
        val deferred = CompletableDeferred<PurchaseOutcome>()
        pendingPurchase = deferred
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(plan.offerToken)
                        .build(),
                ),
            )
            .build()
        val launch = withContext(Dispatchers.Main) { client.launchBillingFlow(activity, params) }
        if (launch.responseCode != BillingResponseCode.OK) {
            pendingPurchase = null
            if (launch.responseCode == BillingResponseCode.USER_CANCELED) return PurchaseOutcome.Canceled
            throw NetworkException.Unknown()
        }
        return deferred.await()
    }

    override suspend fun restore(): Boolean {
        refreshPurchases()
        return _isPremium.value
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        val deferred = pendingPurchase
        pendingPurchase = null
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch {
                val outcome = handlePurchases(purchases.orEmpty())
                deferred?.complete(outcome)
            }
            BillingResponseCode.USER_CANCELED -> deferred?.complete(PurchaseOutcome.Canceled)
            BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch {
                refreshPurchases()
                deferred?.complete(PurchaseOutcome.Purchased)
            }
            else -> deferred?.completeExceptionally(NetworkException.Unknown())
        }
    }

    private suspend fun refreshPurchases() {
        ensureConnected()
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build()
        val purchases = suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { result, list ->
                if (result.responseCode == BillingResponseCode.OK) cont.resumeOnce(list) else cont.failOnce(NetworkException.Connection())
            }
        }
        handlePurchases(purchases, replaceStatus = true)
    }

    /** Grants Pro for active purchases and acknowledges new ones within Play's 3-day window. */
    private suspend fun handlePurchases(purchases: List<Purchase>, replaceStatus: Boolean = false): PurchaseOutcome {
        val productId = remoteConfig.config.value.subscriptionProductId
        val active = purchases.filter { productId in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        active.filterNot { it.isAcknowledged }.forEach { acknowledge(it.purchaseToken) }
        val premium = active.isNotEmpty()
        if (replaceStatus || premium) {
            _isPremium.value = premium
            premiumCache.write(premium)
        }
        return when {
            premium -> PurchaseOutcome.Purchased
            purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> PurchaseOutcome.Pending
            else -> PurchaseOutcome.Canceled
        }
    }

    private suspend fun acknowledge(token: String) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
        suspendCancellableCoroutine { cont -> client.acknowledgePurchase(params) { cont.resumeOnce(Unit) } }
    }

    private suspend fun queryProduct(productId: String): ProductDetails? {
        ensureConnected()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(ProductType.SUBS)
                        .build(),
                ),
            )
            .build()
        return suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { result, details ->
                if (result.responseCode == BillingResponseCode.OK) {
                    cont.resumeOnce(details.productDetailsList.firstOrNull())
                } else {
                    cont.failOnce(NetworkException.Connection())
                }
            }
        }
    }

    private suspend fun ensureConnected() {
        if (client.isReady) return
        suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingResponseCode.OK) cont.resumeOnce(Unit) else cont.failOnce(NetworkException.Connection())
                }

                // Automatic reconnection is enabled, so nothing to do here.
                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    private fun periodOf(iso: String): PlanPeriod = when (iso) {
        "P1W" -> PlanPeriod.Week
        "P1M" -> PlanPeriod.Month
        "P1Y" -> PlanPeriod.Year
        else -> PlanPeriod.Other
    }
}

/** Billing callbacks can arrive more than once (automatic reconnection); only the first one counts. */
private fun <T> CancellableContinuation<T>.resumeOnce(value: T) {
    if (isActive) resume(value)
}

private fun CancellableContinuation<*>.failOnce(error: Throwable) {
    if (isActive) resumeWithException(error)
}

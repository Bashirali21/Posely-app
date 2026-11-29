package com.posely.data.monetization.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.posely.data.monetization.domain.model.MonetizationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * The app plan from the single Remote Config parameter [KEY] (a JSON value, template
 * in remote_config/app_plan.json). Read once per launch, cached for an hour. Any field
 * left out, a missing parameter, or no google-services.json falls back to [AppPlanDto]'s
 * defaults, so the app always runs.
 */
@Single
internal class RemoteConfigSource(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val _config = MutableStateFlow(AppPlanDto().toConfig())
    val config: StateFlow<MonetizationConfig> = _config.asStateFlow()

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            scope.launch { fetch() }
        }
    }

    private suspend fun fetch() {
        val remote = Firebase.remoteConfig
        // The last activated plan first (works offline), then a fresh one.
        publish(remote.getString(KEY))
        try {
            remote.setConfigSettingsAsync(remoteConfigSettings { minimumFetchIntervalInSeconds = 3600 }).await()
            remote.fetchAndActivate().await()
            publish(remote.getString(KEY))
        } catch (_: FirebaseRemoteConfigException) {
            // Offline or throttled: a named background refresh, so the last activated values stay.
        }
    }

    private fun publish(raw: String) {
        if (raw.isBlank()) return
        try {
            _config.value = json.decodeFromString<AppPlanDto>(raw).toConfig()
        } catch (_: SerializationException) {
            // A bad paste in the console: keep the current plan rather than break the app.
        } catch (_: IllegalArgumentException) {
        }
    }

    private companion object {
        const val KEY = "app_plan"
    }
}

/** Wire shape of the "app_plan" JSON; every default is what the app uses until one is published. */
@Serializable
private data class AppPlanDto(
    /** Pose ids that are Pro. Empty = the first [freePerCategory] poses of each category are free. */
    @SerialName("pro_pose_ids") val proPoseIds: List<String> = emptyList(),
    @SerialName("free_per_category") val freePerCategory: Int = 4,
    /** How long one rewarded ad unlocks a pose. */
    @SerialName("reward_unlock_hours") val rewardUnlockHours: Int = 24,
    @SerialName("ads_enabled") val adsEnabled: Boolean = true,
    /** Play Console subscription id. */
    @SerialName("subscription_product_id") val subscriptionProductId: String = "posely_pro",
    /** AdMob rewarded unit; the default is Google's public test unit, replace it before release. */
    @SerialName("rewarded_ad_unit_id") val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
)

private fun AppPlanDto.toConfig() = MonetizationConfig(
    proPoseIds = proPoseIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
    freePerCategory = freePerCategory.coerceAtLeast(0),
    rewardUnlockHours = rewardUnlockHours.coerceAtLeast(1),
    adsEnabled = adsEnabled,
    subscriptionProductId = subscriptionProductId.ifBlank { "posely_pro" },
    rewardedAdUnitId = rewardedAdUnitId.ifBlank { "ca-app-pub-3940256099942544/5224354917" },
)

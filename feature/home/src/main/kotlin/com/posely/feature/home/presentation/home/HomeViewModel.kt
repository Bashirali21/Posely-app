package com.posely.feature.home.presentation.home

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.monetization.domain.repository.EntitlementRepository
import com.posely.data.monetization.domain.repository.NetworkStatusRepository
import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.poses.domain.repository.PoseRepository
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.data.settings.domain.repository.SettingsRepository
import com.posely.feature.home.presentation.home.mapper.toCategoryUiModels
import com.posely.feature.home.presentation.home.mapper.toFeed
import com.posely.feature.home.presentation.home.model.FeedFilter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.KoinViewModel
import java.time.LocalDate

@KoinViewModel
class HomeViewModel(
    private val poses: PoseRepository,
    private val entitlements: EntitlementRepository,
    private val settings: SettingsRepository,
    private val network: NetworkStatusRepository,
    private val analytics: Analytics,
) : BaseViewModel<HomeUiAction, HomeUiState, HomeUiEffect>(HomeUiState()) {

    private val filter = MutableStateFlow(FeedFilter.ForYou)
    private var loadJob: Job? = null
    private var remoteLogged = false

    init {
        load()
        launchGuarded(onError = ::emitError) {
            network.getIsOnlineStream().collect { online -> updateState { copy(isOnline = online) } }
        }
    }

    init {
        analytics.log(AnalyticsEvents.HOME_VIEW)
    }

    override fun onAction(action: HomeUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        if (action is HomeUiAction.OnPoseClick) analytics.log(AnalyticsEvents.poseClick(action.poseId))
        when (action) {
            is HomeUiAction.OnPoseClick -> openPose(action.poseId, action.variantKey)
            is HomeUiAction.OnCategoryClick -> sendEffect(HomeUiEffect.OpenCategory(action.categoryId))
            is HomeUiAction.OnFilterClick -> filter.value = action.filter
            HomeUiAction.OnTemplatePromoClick -> sendEffect(HomeUiEffect.OpenTemplates)
            HomeUiAction.OnSavedClick -> sendEffect(HomeUiEffect.OpenSaved)
            HomeUiAction.OnProClick -> sendEffect(HomeUiEffect.OpenPaywall)
            HomeUiAction.OnSettingsClick -> sendEffect(HomeUiEffect.OpenSettings)
            HomeUiAction.OnMyPhotosClick -> sendEffect(HomeUiEffect.OpenMyPhotos)
            HomeUiAction.OnRetryClick -> load()
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        // First load with nothing on screen: failures are inline with Retry.
        loadJob = launchGuarded(
            onError = { error -> updateState { copy(isLoading = false, error = error) } },
            onStart = { updateState { copy(isLoading = true, error = null) } },
        ) {
            combine(
                poses.getCatalogStream(),
                entitlements.getAccessStream(),
                settings.getSettingsStream(),
                filter,
            ) { catalog, access, s, f -> HomeInputs(catalog, access, s.genderPreference, f) }
                .collect { (catalog, access, preference, f) ->
                    if (catalog.isRemote && !remoteLogged) {
                        remoteLogged = true
                        analytics.log(AnalyticsEvents.TEMPLATES_REMOTE_LOADED)
                    }
                    updateState {
                        copy(
                            isLoading = false,
                            error = null,
                            isPremium = access.isPremium,
                            categories = catalog.toCategoryUiModels(preference, LocalDate.now()),
                            filter = f,
                            feed = catalog.toFeed(f, preference, access, System.currentTimeMillis()),
                            // Face templates are no use in a face-free feed.
                            showTemplatePromo = f != FeedFilter.NoFace,
                        )
                    }
                }
        }
    }

    private fun openPose(poseId: String, variantKey: String) {
        val card = currentState.feed.firstOrNull { it.poseId == poseId && it.variantKey == variantKey } ?: return
        sendEffect(
            if (card.isLocked) HomeUiEffect.ShowUnlock(poseId, variantKey) else HomeUiEffect.OpenCamera(poseId, variantKey),
        )
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun HomeUiAction.analyticsEvent(): String? = when (this) {
    is HomeUiAction.OnPoseClick -> AnalyticsEvents.HOME_POSE_CLICK
    is HomeUiAction.OnCategoryClick -> AnalyticsEvents.homeCategoryClick(categoryId)
    is HomeUiAction.OnFilterClick -> AnalyticsEvents.homeFilterClick(
        when (filter) {
            FeedFilter.ForYou -> "for_you"
            FeedFilter.Women -> "women"
            FeedFilter.Men -> "men"
            FeedFilter.NoFace -> "no_face"
        },
    )
    HomeUiAction.OnTemplatePromoClick -> AnalyticsEvents.TEMPLATE_PROMO_CLICK
    HomeUiAction.OnSavedClick -> AnalyticsEvents.HOME_SAVED_CLICK
    HomeUiAction.OnProClick -> AnalyticsEvents.HOME_PRO_CLICK
    HomeUiAction.OnSettingsClick -> AnalyticsEvents.HOME_SETTINGS_CLICK
    HomeUiAction.OnMyPhotosClick -> AnalyticsEvents.HOME_MY_PHOTOS_CLICK
    HomeUiAction.OnRetryClick -> null
}

/** Everything the Home screen is built from, gathered from its four streams. */
private data class HomeInputs(
    val catalog: PoseCatalog,
    val access: AccessState,
    val preference: GenderPreference,
    val filter: FeedFilter,
)

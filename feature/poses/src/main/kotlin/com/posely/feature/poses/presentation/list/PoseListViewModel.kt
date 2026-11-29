package com.posely.feature.poses.presentation.list

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.monetization.domain.repository.EntitlementRepository
import com.posely.data.poses.domain.model.BrowseSession
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseOutline
import com.posely.data.poses.domain.repository.PoseRepository
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.data.settings.domain.repository.SettingsRepository
import com.posely.feature.poses.navigation.SAVED_CATEGORY
import com.posely.feature.poses.presentation.list.mapper.availableFilters
import com.posely.feature.poses.presentation.list.mapper.isVisibleFor
import com.posely.feature.poses.presentation.list.mapper.matches
import com.posely.feature.poses.presentation.list.mapper.toCardUiModel
import com.posely.feature.poses.presentation.list.mapper.variantKeys
import com.posely.feature.poses.presentation.list.model.PoseCardUiModel
import com.posely.feature.poses.presentation.list.model.PoseFilter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PoseListViewModel(
    @InjectedParam private val categoryId: String,
    private val poses: PoseRepository,
    private val entitlements: EntitlementRepository,
    private val settings: SettingsRepository,
    private val analytics: Analytics,
) : BaseViewModel<PoseListUiAction, PoseListUiState, PoseListUiEffect>(
    PoseListUiState(isSavedList = categoryId == SAVED_CATEGORY),
) {

    private var loadJob: Job? = null
    private var allCards: List<PoseCardUiModel> = emptyList()

    // Outlines are immutable files: parse each once per screen.
    private val outlineCache = mutableMapOf<String, PoseOutline?>()

    init {
        load()
    }

    init {
        analytics.log(AnalyticsEvents.POSE_LIST_VIEW)
    }

    override fun onAction(action: PoseListUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        if (action is PoseListUiAction.OnPoseClick) analytics.log(AnalyticsEvents.poseClick(action.poseId))
        when (action) {
            is PoseListUiAction.OnFilterClick -> updateState {
                copy(filter = action.filter, cards = allCards.filter { action.filter.matches(it.type) })
            }
            is PoseListUiAction.OnPoseClick -> openPose(action.poseId)
            is PoseListUiAction.OnSaveClick -> launchGuarded(onError = ::emitError) { poses.toggleSaved(action.poseId) }
            PoseListUiAction.OnBackClick -> sendEffect(PoseListUiEffect.Close)
            PoseListUiAction.OnRetryClick -> load()
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        loadJob = launchGuarded(
            onError = { error -> updateState { copy(isLoading = false, error = error) } },
            onStart = { updateState { copy(isLoading = true, error = null) } },
        ) {
            val catalog = poses.getCatalog()
            val category = catalog.categories.firstOrNull { it.id == categoryId }
            updateState { copy(title = category?.name.orEmpty(), colorHex = category?.colorHex ?: colorHex) }

            combine(
                entitlements.getAccessStream(),
                settings.getSettingsStream(),
                poses.getSavedPoseIdsStream(),
            ) { access, s, saved -> Snapshot(access, s.genderPreference, saved) }
                .collect { snap ->
                    val source: List<Pose> = if (categoryId == SAVED_CATEGORY) {
                        catalog.poses.filter { it.id in snap.saved }
                    } else {
                        // Fresh order every app launch, steady while browsing.
                        catalog.posesIn(categoryId).shuffled(BrowseSession.randomFor("category_$categoryId"))
                    }
                    val now = System.currentTimeMillis()
                    allCards = source
                        .filter { it.isVisibleFor(snap.preference) }
                        .map { pose ->
                            val path = pose.preferredVariant(snap.preference.variantKeys()).outlinePath
                            val outline = outlineCache.getOrPut(path) { poses.getOutline(path) }
                            pose.toCardUiModel(catalog, snap.access, snap.preference, snap.saved, outline, now)
                        }
                    updateState {
                        copy(
                            isLoading = false,
                            error = null,
                            availableFilters = allCards.availableFilters(),
                            cards = allCards.filter { filter.matches(it.type) },
                        )
                    }
                }
        }
    }

    private fun openPose(poseId: String) {
        val card = currentState.cards.firstOrNull { it.poseId == poseId } ?: return
        sendEffect(
            if (card.isLocked) {
                PoseListUiEffect.ShowUnlock(card.poseId, card.variantKey)
            } else {
                PoseListUiEffect.OpenCamera(card.poseId, card.variantKey)
            },
        )
    }

    private data class Snapshot(
        val access: AccessState,
        val preference: GenderPreference,
        val saved: Set<String>,
    )
}

/** The analytics event for an action; null when it isn't tracked. */
private fun PoseListUiAction.analyticsEvent(): String? = when (this) {
    is PoseListUiAction.OnPoseClick -> AnalyticsEvents.POSE_LIST_POSE_CLICK
    is PoseListUiAction.OnSaveClick -> AnalyticsEvents.POSE_LIST_SAVE_CLICK
    else -> null
}

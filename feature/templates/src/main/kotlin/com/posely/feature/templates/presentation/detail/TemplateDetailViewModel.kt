package com.posely.feature.templates.presentation.detail

import com.posely.data.monetization.domain.repository.EntitlementRepository
import com.posely.data.templates.domain.model.SafetyCheckState
import kotlinx.coroutines.Job
import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.photos.domain.repository.PhotoRepository
import com.posely.data.templates.domain.model.GenerationFailure
import com.posely.data.templates.domain.model.ReportReason
import com.posely.data.templates.domain.repository.GenerationRepository
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import java.io.File

@KoinViewModel
class TemplateDetailViewModel(
    @InjectedParam private val templateId: String,
    private val templates: TemplateRepository,
    private val generation: GenerationRepository,
    private val photos: PhotoRepository,
    private val entitlement: EntitlementRepository,
    private val analytics: Analytics,
) : BaseViewModel<TemplateDetailUiAction, TemplateDetailUiState, TemplateDetailUiEffect>(
    TemplateDetailUiState(
        template = templates.catalog.value.find(templateId),
        aiReady = templates.aiConfig.value.isReady,
        triesLeft = generation.triesLeft(),
    ),
) {

    init {
        analytics.log(AnalyticsEvents.TEMPLATE_DETAIL_VIEW)
        launchGuarded(onError = {}) {
            entitlement.getAccessStream().collect { access -> updateState { copy(showTries = !access.isPremium) } }
        }
    }

    override fun onAction(action: TemplateDetailUiAction) {
        when (action) {
            TemplateDetailUiAction.OnBackClick -> {
                val s = currentState
                // Leaving now would throw away work: a photo still being made, or a finished one that was never saved.
                val losesWork = s.phase == DetailPhase.Generating || (s.phase == DetailPhase.Done && s.result != null && s.savedUri == null)
                if (losesWork) updateState { copy(showDiscard = true) } else sendEffect(TemplateDetailUiEffect.Close)
            }
            TemplateDetailUiAction.OnDiscardDismiss -> updateState { copy(showDiscard = false) }
            TemplateDetailUiAction.OnDiscardConfirm -> {
                generateJob?.cancel()
                updateState { copy(showDiscard = false, phase = DetailPhase.Idle, downloadingSafety = false, safetyPercent = null) }
                sendEffect(TemplateDetailUiEffect.Close)
            }
            TemplateDetailUiAction.OnAddPhotoClick -> sendEffect(TemplateDetailUiEffect.PickPhoto)
            is TemplateDetailUiAction.OnPhotoPicked -> {
                analytics.log(AnalyticsEvents.TEMPLATE_PHOTO_PICKED)
                updateState { copy(photoUri = action.uri, failure = null) }
            }
            is TemplateDetailUiAction.OnTweakChange -> updateState {
                // Only a template that prints the user's own text (a year or a name) has this box.
                val input = template?.textInput
                val cleaned = when (input?.kind) {
                    "year" -> action.text.filter { it.isDigit() }
                    else -> action.text.filter { it.isLetter() || it == ' ' || it == '\'' || it == '-' }
                }
                copy(tweak = cleaned.take(input?.maxLength ?: 0), failure = null)
            }
            TemplateDetailUiAction.OnCreateClick -> create()
            TemplateDetailUiAction.OnConsentAccept -> {
                analytics.log(AnalyticsEvents.TEMPLATE_CONSENT_ACCEPT)
                generation.giveConsent()
                updateState { copy(showConsent = false) }
                generate()
            }
            TemplateDetailUiAction.OnConsentDismiss -> updateState { copy(showConsent = false) }
            TemplateDetailUiAction.OnSaveClick -> {
                analytics.log(AnalyticsEvents.TEMPLATE_SAVE_CLICK)
                save(share = false)
            }
            TemplateDetailUiAction.OnShareClick -> {
                analytics.log(AnalyticsEvents.TEMPLATE_SHARE_CLICK)
                save(share = true)
            }
            TemplateDetailUiAction.OnReportClick -> {
                analytics.log(AnalyticsEvents.TEMPLATE_REPORT_CLICK)
                updateState { copy(showReport = true) }
            }
            TemplateDetailUiAction.OnReportDismiss -> updateState { copy(showReport = false) }
            is TemplateDetailUiAction.OnReportReason -> report(action.reason)
            TemplateDetailUiAction.OnSafetyCancel -> cancelSafetyDownload()
            TemplateDetailUiAction.OnBlockedDismiss -> {
                val wasPhoto = currentState.failure == FailureKind.BlockedInput
                updateState { copy(failure = null, photoUri = if (wasPhoto) null else photoUri) }
                if (wasPhoto) sendEffect(TemplateDetailUiEffect.PickPhoto)
            }
            TemplateDetailUiAction.OnTryAnotherClick -> updateState {
                copy(phase = DetailPhase.Idle, result = null, generationId = null, savedUri = null, reported = false, failure = null)
            }
        }
    }

    private fun create() {
        val state = currentState
        if (state.phase == DetailPhase.Generating) return
        analytics.log(AnalyticsEvents.TEMPLATE_CREATE_CLICK)
        when {
            !state.aiReady -> updateState { copy(failure = FailureKind.NotConfigured) }
            state.photoUri == null -> sendEffect(TemplateDetailUiEffect.PickPhoto)
            state.template?.textInput != null && !textLooksComplete(state) -> updateState { copy(failure = FailureKind.TextNeeded) }
            !generation.hasConsent() -> updateState { copy(showConsent = true) }
            else -> generate()
        }
    }

    /** A year needs four digits; a name needs at least one letter. */
    private fun textLooksComplete(state: TemplateDetailUiState): Boolean {
        val input = state.template?.textInput ?: return true
        val text = state.tweak.trim()
        return if (input.kind == "year") text.length == 4 else text.any { it.isLetter() }
    }

    private var generateJob: Job? = null

    /** Waits for the on-device safety check, showing download progress. False when it could not be fetched. */
    private suspend fun prepareSafetyCheck(): Boolean {
        var ready = false
        generation.prepareSafetyCheck().collect { state ->
            when (state) {
                is SafetyCheckState.Downloading -> updateState { copy(downloadingSafety = true, safetyPercent = state.percent) }
                SafetyCheckState.Ready -> { ready = true; updateState { copy(downloadingSafety = false, safetyPercent = null) } }
                SafetyCheckState.Failed -> updateState { copy(downloadingSafety = false, safetyPercent = null) }
            }
        }
        return ready
    }

    private fun cancelSafetyDownload() {
        generateJob?.cancel()
        updateState { copy(phase = DetailPhase.Idle, downloadingSafety = false, safetyPercent = null) }
    }

    private fun generate() {
        val state = currentState
        val uri = state.photoUri ?: return
        if (state.phase == DetailPhase.Generating) return
        generateJob = launchGuarded(
            onError = { error ->
                updateState { copy(phase = DetailPhase.Idle, downloadingSafety = false) }
                emitError(error)
            },
            onStart = { updateState { copy(phase = DetailPhase.Generating, failure = null, reported = false, savedUri = null) } },
        ) {
            try {
                if (!prepareSafetyCheck()) {
                    updateState { copy(phase = DetailPhase.Idle, downloadingSafety = false, failure = FailureKind.SafetyUnavailable) }
                    return@launchGuarded
                }
                val image = generation.generate(templateId, uri, state.tweak)
                analytics.log(AnalyticsEvents.TEMPLATE_GENERATED)
                updateState {
                    copy(phase = DetailPhase.Done, result = image.bytes, generationId = image.generationId, triesLeft = image.triesLeft)
                }
            } catch (failure: GenerationFailure) {
                analytics.log(if (failure.isBlock()) AnalyticsEvents.TEMPLATE_BLOCKED else AnalyticsEvents.TEMPLATE_FAILED)
                updateState { copy(phase = DetailPhase.Idle, failure = failure.toKind()) }
            }
        }
    }

    /** Puts the result in the phone gallery and My photos once; share reuses that copy. */
    private fun save(share: Boolean) {
        val state = currentState
        val bytes = state.result ?: return
        if (state.isSaving) return
        launchGuarded(
            onError = { error ->
                updateState { copy(isSaving = false) }
                emitError(error)
            },
            onStart = { updateState { copy(isSaving = true) } },
        ) {
            val uri = state.savedUri ?: withContext(Dispatchers.IO) {
                val path = photos.createCaptureFile()
                File(path).writeBytes(bytes)
                photos.saveCapture(path).uri
            }
            updateState { copy(isSaving = false, savedUri = uri) }
            if (share) sendEffect(TemplateDetailUiEffect.SharePhoto(uri))
        }
    }

    private fun report(reason: ReportReason) {
        val state = currentState
        val id = state.generationId ?: return
        updateState { copy(showReport = false) }
        launchGuarded(onError = { error -> emitError(error) }) {
            try {
                generation.report(id, reason, state.result)
                analytics.log(AnalyticsEvents.TEMPLATE_REPORT_SENT)
                analytics.log(AnalyticsEvents.templateReportReason(reason.wire))
                updateState { copy(reported = true, result = null) }
            } catch (_: GenerationFailure) {
                // The report could not reach the server: the user can try again.
            }
        }
    }

    private companion object {
        const val MAX_TWEAK = 140
    }
}

private fun GenerationFailure.isBlock(): Boolean =
    this is GenerationFailure.BlockedInput || this is GenerationFailure.BlockedOutput || this is GenerationFailure.BlockedText

private fun GenerationFailure.toKind(): FailureKind = when (this) {
    is GenerationFailure.BlockedInput -> FailureKind.BlockedInput
    is GenerationFailure.BlockedOutput -> FailureKind.BlockedOutput
    is GenerationFailure.BlockedText -> FailureKind.BlockedText
    is GenerationFailure.NoTriesLeft -> FailureKind.NoTriesLeft
    is GenerationFailure.SlowDown -> FailureKind.SlowDown
    is GenerationFailure.NotConfigured -> FailureKind.NotConfigured
    is GenerationFailure.BadPhoto -> FailureKind.BadPhoto
    is GenerationFailure.Unavailable -> FailureKind.Unavailable
}

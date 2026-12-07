package com.posely.feature.templates.presentation.detail

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.data.templates.domain.model.ReportReason
import com.posely.data.templates.domain.model.Template

enum class DetailPhase { Idle, Generating, Done }

/** Why the last attempt gave no photo; each maps to a plain message. */
enum class FailureKind { BlockedInput, BlockedOutput, BlockedText, NoTriesLeft, SlowDown, Unavailable, NotConfigured, BadPhoto, SafetyUnavailable, TextNeeded }

class TemplateDetailUiState(
    val template: Template? = null,
    val aiReady: Boolean = false,
    /** Gallery address from the system photo picker. */
    val photoUri: String? = null,
    val tweak: String = "",
    val phase: DetailPhase = DetailPhase.Idle,
    /** The finished JPEG; only in memory until the user saves it. */
    val result: ByteArray? = null,
    val generationId: String? = null,
    val triesLeft: Int? = null,
    val failure: FailureKind? = null,
    val showConsent: Boolean = false,
    val showReport: Boolean = false,
    val reported: Boolean = false,
    val savedUri: String? = null,
    val isSaving: Boolean = false,
    /** True while the one-time safety check download runs; [safetyPercent] is null until sizes are known. */
    val downloadingSafety: Boolean = false,
    val safetyPercent: Int? = null,
    /** The "N free tries left" line only makes sense while Pro exists; hidden when everyone has Pro. */
    val showTries: Boolean = false,
    /** The "leave and lose this?" dialog, shown on back while a photo is being made or is not saved yet. */
    val showDiscard: Boolean = false,
) : UiState {
    fun copy(
        template: Template? = this.template,
        aiReady: Boolean = this.aiReady,
        photoUri: String? = this.photoUri,
        tweak: String = this.tweak,
        phase: DetailPhase = this.phase,
        result: ByteArray? = this.result,
        generationId: String? = this.generationId,
        triesLeft: Int? = this.triesLeft,
        failure: FailureKind? = this.failure,
        showConsent: Boolean = this.showConsent,
        showReport: Boolean = this.showReport,
        reported: Boolean = this.reported,
        savedUri: String? = this.savedUri,
        isSaving: Boolean = this.isSaving,
        downloadingSafety: Boolean = this.downloadingSafety,
        safetyPercent: Int? = this.safetyPercent,
        showTries: Boolean = this.showTries,
        showDiscard: Boolean = this.showDiscard,
    ) = TemplateDetailUiState(
        template, aiReady, photoUri, tweak, phase, result, generationId, triesLeft, failure,
        showConsent, showReport, reported, savedUri, isSaving, downloadingSafety, safetyPercent, showTries, showDiscard,
    )
}

sealed interface TemplateDetailUiAction : UiAction {
    data object OnBackClick : TemplateDetailUiAction
    data object OnAddPhotoClick : TemplateDetailUiAction
    data class OnPhotoPicked(val uri: String) : TemplateDetailUiAction
    data class OnTweakChange(val text: String) : TemplateDetailUiAction
    data object OnCreateClick : TemplateDetailUiAction
    data object OnConsentAccept : TemplateDetailUiAction
    data object OnConsentDismiss : TemplateDetailUiAction
    data object OnSaveClick : TemplateDetailUiAction
    data object OnShareClick : TemplateDetailUiAction
    data object OnReportClick : TemplateDetailUiAction
    data object OnReportDismiss : TemplateDetailUiAction
    data class OnReportReason(val reason: ReportReason) : TemplateDetailUiAction
    data object OnTryAnotherClick : TemplateDetailUiAction
    data object OnSafetyCancel : TemplateDetailUiAction
    data object OnDiscardConfirm : TemplateDetailUiAction
    data object OnDiscardDismiss : TemplateDetailUiAction
    /** Closes the "blocked" dialog; for a blocked photo it also clears it and opens the picker again. */
    data object OnBlockedDismiss : TemplateDetailUiAction
}

sealed interface TemplateDetailUiEffect : UiEffect {
    data object Close : TemplateDetailUiEffect
    data object PickPhoto : TemplateDetailUiEffect
    data class SharePhoto(val uri: String) : TemplateDetailUiEffect
}

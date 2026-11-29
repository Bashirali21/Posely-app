package com.posely.data.templates.domain.repository

import kotlinx.coroutines.flow.Flow
import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.GeneratedImage
import com.posely.data.templates.domain.model.SafetyCheckState
import com.posely.data.templates.domain.model.ReportReason
import com.posely.data.templates.domain.model.TemplateCatalog
import kotlinx.coroutines.flow.StateFlow

/** The template catalog and AI settings, from Remote Config with an offline bundle behind them. */
interface TemplateRepository {
    val catalog: StateFlow<TemplateCatalog>
    val aiConfig: StateFlow<AiConfig>
}

/** Puts the user into a template with Runware. */
interface GenerationRepository {
    /** Free tries left today on this phone. */
    fun triesLeft(): Int

    /** Gets the on-device safety check ready, reporting download progress. Ends with Ready or Failed. */
    fun prepareSafetyCheck(): Flow<SafetyCheckState>

    /** True once the user accepted the "your photo is sent to an AI service" note. */
    fun hasConsent(): Boolean
    fun giveConsent()

    /**
     * Sends [photoUri] (a content address from the system photo picker) and [tweak] for [templateId].
     * Throws [com.posely.data.templates.domain.model.GenerationFailure] for expected refusals and
     * [com.posely.core.error.NetworkException] for transport problems.
     */
    suspend fun generate(templateId: String, photoUri: String, tweak: String): GeneratedImage

    /** Records that the user flagged a result (there is no server, so the view model logs the reason). */
    suspend fun report(generationId: String, reason: ReportReason, image: ByteArray?)
}

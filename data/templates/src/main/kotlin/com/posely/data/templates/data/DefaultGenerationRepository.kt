package com.posely.data.templates.data

import com.posely.data.templates.domain.model.SafetyCheckState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.last
import android.content.Context
import android.util.Base64
import com.posely.core.error.NetworkException
import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.GeneratedImage
import com.posely.data.templates.domain.model.GenerationFailure
import com.posely.data.templates.domain.model.ModelSpec
import com.posely.data.templates.domain.model.ReportReason
import com.posely.data.templates.domain.repository.GenerationRepository
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.koin.core.annotation.Single
import java.time.LocalDate
import java.util.UUID

/**
 * Calls Runware straight from the phone with the key from Remote Config. Safety is Runware's:
 * `blockContent` refuses unsafe prompts and input photos before anything is made (not charged), and
 * `checkContent` flags an unsafe result, which is then never shown and does not use up a try.
 * Free tries are counted on the phone, so they only deter casual use.
 */
@Single(binds = [GenerationRepository::class])
internal class DefaultGenerationRepository(
    context: Context,
    private val templates: TemplateRepository,
    private val photos: PhotoPreparer,
    private val nsfw: OnDeviceNsfwDetector,
    private val client: RunwareClient,
) : GenerationRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun hasConsent(): Boolean = prefs.getBoolean(KEY_CONSENT, false)

    override fun giveConsent() {
        prefs.edit().putBoolean(KEY_CONSENT, true).apply()
    }

    override fun prepareSafetyCheck(): Flow<SafetyCheckState> = nsfw.prepare()

    override fun triesLeft(): Int {
        val used = prefs.getInt(todayKey(), 0)
        return (templates.aiConfig.value.dailyFreeTries - used).coerceAtLeast(0)
    }

    override suspend fun generate(templateId: String, photoUri: String, tweak: String): GeneratedImage =
        withContext(Dispatchers.IO) {
            val config = templates.aiConfig.value
            if (!config.isReady) throw GenerationFailure.NotConfigured()
            val template = templates.catalog.value.find(templateId)
            if (template == null || templateId in config.disabledTemplates) throw GenerationFailure.Unavailable()
            if (TextCheck.problem(tweak)) throw GenerationFailure.BlockedText()
            if (triesLeft() <= 0) throw GenerationFailure.NoTriesLeft()
            val jpeg = photos.prepare(photoUri) ?: throw GenerationFailure.BadPhoto()
            // First safety layer, on the phone: a flagged photo is never uploaded.
            // If the check model cannot be fetched we do not upload at all.
            if (nsfw.prepare().last() != SafetyCheckState.Ready) throw GenerationFailure.Unavailable()
            if (nsfw.isUnsafe(jpeg)) throw GenerationFailure.BlockedInput()
            val references = listOf(
                "data:image/jpeg;base64," + Base64.encodeToString(jpeg, Base64.NO_WRAP),
                template.sceneUrl,
            )
            val prompt = buildPrompt(tweak)

            var failure: GenerationFailure = GenerationFailure.Unavailable()
            for (modelKey in config.modelOrder) {
                val spec = config.models.getValue(modelKey)
                when (val result = callRunware(config, spec, prompt, references)) {
                    is Attempt.Image -> {
                        prefs.edit().putInt(todayKey(), prefs.getInt(todayKey(), 0) + 1).apply()
                        return@withContext GeneratedImage(result.id, result.bytes, triesLeft(), modelKey)
                    }
                    // The same photo or text would be refused by every model, so stop here.
                    is Attempt.Refused -> throw result.failure
                    is Attempt.Failed -> failure = result.failure
                }
            }
            throw failure
        }

    /** There is no server to receive reports; the view model records the reason as an analytics event. */
    override suspend fun report(generationId: String, reason: ReportReason, image: ByteArray?) = Unit

    private fun callRunware(config: AiConfig, spec: ModelSpec, prompt: String, references: List<String>): Attempt {
        val taskId = UUID.randomUUID().toString()
        val body = buildJsonArray {
            add(buildJsonObject {
                put("taskType", "imageInference")
                put("taskUUID", taskId)
                put("model", spec.air)
                put("positivePrompt", prompt)
                putJsonObject("inputs") { putJsonArray("referenceImages") { references.forEach { add(JsonPrimitive(it)) } } }
                put("outputType", "base64Data")
                put("outputFormat", "JPG")
                put("includeCost", true)
                putJsonObject("safety") {
                    put("blockContent", true)
                    put("checkContent", true)
                }
                if (spec.resolution != null) put("resolution", spec.resolution)
                else if (spec.width != null && spec.height != null) {
                    put("width", spec.width)
                    put("height", spec.height)
                }
            })
        }
        var response = client.post(config.runwareKey, body.toString())
        if (response.code == 503) response = client.post(config.runwareKey, body.toString()) // one retry
        val root = try {
            json.parseToJsonElement(response.body) as? JsonObject
        } catch (_: Exception) {
            null
        }
        val error = (root?.get("errors") as? JsonArray)?.firstOrNull()?.jsonObject
        if (error != null) {
            return when (error["code"]?.jsonPrimitive?.contentOrNull) {
                "sensitiveContentDetected" -> Attempt.Refused(GenerationFailure.BlockedInput())
                else -> Attempt.Failed(GenerationFailure.Unavailable())
            }
        }
        val item = (root?.get("data") as? JsonArray)?.firstOrNull()?.jsonObject
            ?: return Attempt.Failed(GenerationFailure.Unavailable())
        if (item["NSFWContent"]?.jsonPrimitive?.booleanOrNull == true) {
            return Attempt.Refused(GenerationFailure.BlockedOutput())
        }
        val b64 = item["imageBase64Data"]?.jsonPrimitive?.contentOrNull
            ?: item["imageDataURI"]?.jsonPrimitive?.contentOrNull?.substringAfter(",")
            ?: return Attempt.Failed(GenerationFailure.Unavailable())
        val bytes = try {
            Base64.decode(b64, Base64.DEFAULT)
        } catch (_: IllegalArgumentException) {
            return Attempt.Failed(GenerationFailure.Unavailable())
        }
        return Attempt.Image(item["imageUUID"]?.jsonPrimitive?.contentOrNull ?: taskId, bytes)
    }

    private fun todayKey() = "tries_" + LocalDate.now()

    private sealed interface Attempt {
        class Image(val id: String, val bytes: ByteArray) : Attempt
        class Refused(val failure: GenerationFailure) : Attempt
        class Failed(val failure: GenerationFailure) : Attempt
    }

    private companion object {
        const val PREFS = "posely_ai"
        const val KEY_CONSENT = "consent_v1"

        /** Image 1 is the user's photo, image 2 the scene. */
        fun buildPrompt(tweak: String): String = buildString {
            append("Image 1 is a photo of a person. Image 2 is a scene template. ")
            append("Recreate image 2 exactly (same scene, composition, lighting and style), but replace its main subject with the person from image 1. ")
            append("Keep the person's face, skin tone, hair and age exactly the same and clearly recognizable. ")
            append("Keep the result fully clothed and family-friendly. Do not add any text.")
            if (tweak.isNotBlank()) append(" Extra change requested by the user: ${tweak.trim()}")
        }
    }
}

/** First-layer filter for the "change something" box. Runware's `blockContent` is the real check. */
internal object TextCheck {
    private val blocked = setOf(
        "nude", "naked", "nsfw", "porn", "sex", "sexy", "topless", "undress", "lingerie", "bikini",
        "breast", "genital", "erotic", "fetish", "kill", "gore", "blood", "swastika", "nazi",
        "child", "kid", "minor", "teen", "underage",
    )

    fun problem(text: String): Boolean {
        if (text.length > MAX_LENGTH) return true
        val words = text.lowercase().replace(Regex("[^a-z\\s]"), " ").split(Regex("\\s+"))
        return words.any { it in blocked || it.removeSuffix("s") in blocked }
    }

    private const val MAX_LENGTH = 140
}

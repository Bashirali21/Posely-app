package com.posely.data.templates.domain.model

/** A finished AI photo. Never stored by the app until the user taps Save. */
class GeneratedImage(
    val generationId: String,
    val bytes: ByteArray,
    val triesLeft: Int?,
    val model: String?,
)

/** Why the user flagged a result. [wire] is what the server expects. */
enum class ReportReason(val wire: String) {
    Sexual("sexual"),
    Hateful("hateful_or_harassing"),
    Misleading("misleading"),
    Other("other"),
}

/** Expected, user-facing reasons a generation did not produce a photo. */
sealed class GenerationFailure(message: String) : Exception(message) {
    /** The uploaded photo was refused by the safety check. */
    class BlockedInput : GenerationFailure("blocked_input")

    /** The finished image was flagged and is not shown. No try is used. */
    class BlockedOutput : GenerationFailure("blocked_output")

    /** The "change something" text was refused. */
    class BlockedText : GenerationFailure("blocked_text")

    class NoTriesLeft : GenerationFailure("no_tries_left")
    class SlowDown : GenerationFailure("slow_down")

    /** The AI service is down or out of credit; the user can try again later. */
    class Unavailable : GenerationFailure("unavailable")

    /** No Worker address published yet, or AI is switched off. */
    class NotConfigured : GenerationFailure("not_configured")

    /** The photo could not be read from the phone. */
    class BadPhoto : GenerationFailure("bad_photo")
}

/** Progress of getting the on-device safety check (a one-time download from Google Play). */
sealed interface SafetyCheckState {
    data object Ready : SafetyCheckState

    /** [percent] is null until Play reports sizes. */
    data class Downloading(val percent: Int?) : SafetyCheckState

    data object Failed : SafetyCheckState
}

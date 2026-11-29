package com.posely.data.settings.domain.model

/** Languages the app UI ships in. [tag] is the BCP-47 tag Android uses. */
enum class AppLanguage(val tag: String, val nativeName: String) {
    English("en", "English"),
    Urdu("ur", "اردو"),
    Hindi("hi", "हिन्दी"),
    Arabic("ar", "العربية"),
}

/** Which pose variants the user wants to see first. */
enum class GenderPreference { Women, Men, Everyone }

/** Persisted user settings. */
data class AppSettings(
    val onboardingDone: Boolean,
    val genderPreference: GenderPreference,
)

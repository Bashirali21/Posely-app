package com.posely.data.settings.domain.repository

import com.posely.data.settings.domain.model.AppLanguage
import com.posely.data.settings.domain.model.AppSettings
import com.posely.data.settings.domain.model.GenderPreference
import kotlinx.coroutines.flow.Flow

/** User settings shared by onboarding, home and the composition root. */
interface SettingsRepository {
    /** Settings as they change; emits the stored values first. */
    fun getSettingsStream(): Flow<AppSettings>

    /** The language the app currently shows, or null when following the system. */
    fun getCurrentLanguage(): AppLanguage?

    /** Switches the app language; the activity recreates itself in the new locale. */
    suspend fun setLanguage(language: AppLanguage)

    suspend fun setGenderPreference(preference: GenderPreference)

    suspend fun setOnboardingDone()
}

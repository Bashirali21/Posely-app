package com.posely.data.settings.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.posely.core.error.StorageException
import com.posely.data.settings.domain.model.AppLanguage
import com.posely.data.settings.domain.model.AppSettings
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.data.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.io.IOException

@Single(binds = [SettingsRepository::class])
internal class DefaultSettingsRepository(context: Context) : SettingsRepository {

    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("settings") },
    )

    override fun getSettingsStream(): Flow<AppSettings> = store.data
        // A corrupt or unreadable file falls back to defaults instead of crashing startup.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            AppSettings(
                onboardingDone = prefs[OnboardingDone] ?: false,
                genderPreference = prefs[Gender]
                    ?.let { name -> GenderPreference.entries.firstOrNull { it.name == name } }
                    ?: GenderPreference.Everyone,
            )
        }

    override fun getCurrentLanguage(): AppLanguage? {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
        return AppLanguage.entries.firstOrNull { it.tag == tag }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        // AppCompat persists the choice itself (autoStoreLocales) and must run on main.
        withContext(Dispatchers.Main) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }

    override suspend fun setGenderPreference(preference: GenderPreference) = write { it[Gender] = preference.name }

    override suspend fun setOnboardingDone() = write { it[OnboardingDone] = true }

    private suspend fun write(block: (MutablePreferences) -> Unit) {
        try {
            store.edit { block(it) }
        } catch (e: IOException) {
            throw StorageException(e)
        }
    }

    private companion object {
        val OnboardingDone = booleanPreferencesKey("onboarding_done")
        val Gender = stringPreferencesKey("gender_preference")
    }
}

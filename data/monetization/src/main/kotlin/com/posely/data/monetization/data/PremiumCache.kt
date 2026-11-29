package com.posely.data.monetization.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.posely.core.error.StorageException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import java.io.IOException

/** Local cache for Pro status and per-pose ad unlocks ("poseId|expiryMillis"). */
@Single
internal class PremiumCache(context: Context) {

    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("monetization") },
    )

    private val safeData: Flow<Preferences> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    suspend fun read(): Boolean = safeData.first()[Premium] ?: false

    suspend fun write(premium: Boolean) = update { it[Premium] = premium }

    fun getUnlocksStream(): Flow<Map<String, Long>> = safeData.map { prefs ->
        prefs[Unlocks].orEmpty().mapNotNull { entry ->
            val id = entry.substringBefore('|')
            val expiry = entry.substringAfter('|').toLongOrNull() ?: return@mapNotNull null
            id to expiry
        }.toMap()
    }

    suspend fun addUnlock(poseId: String, expiryMillis: Long, nowMillis: Long) = update { prefs ->
        // Drop expired entries and any older unlock of the same pose.
        val kept = prefs[Unlocks].orEmpty().filter { entry ->
            val expiry = entry.substringAfter('|').toLongOrNull() ?: 0L
            expiry > nowMillis && entry.substringBefore('|') != poseId
        }
        prefs[Unlocks] = kept.toSet() + "$poseId|$expiryMillis"
    }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        try {
            store.edit { block(it) }
        } catch (e: IOException) {
            throw StorageException(e)
        }
    }

    private companion object {
        val Premium = booleanPreferencesKey("is_premium")
        val Unlocks = stringSetPreferencesKey("reward_unlocks")
    }
}

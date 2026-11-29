package com.posely.data.poses.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.posely.core.error.StorageException
import com.posely.data.poses.data.local.dto.CatalogDto
import com.posely.data.poses.data.local.dto.OutlineDto
import com.posely.data.poses.data.mapper.toDomain
import com.posely.data.poses.data.remote.RemoteCatalogSource
import com.posely.data.poses.data.remote.RemoteCatalogState
import com.posely.data.poses.data.remote.RemoteOutlineCache
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.poses.domain.model.PoseOutline
import com.posely.data.poses.domain.repository.PoseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import java.io.FileNotFoundException
import java.io.IOException

@Single(binds = [PoseRepository::class])
internal class DefaultPoseRepository(
    private val context: Context,
    private val remoteCatalog: RemoteCatalogSource,
    private val remoteOutlines: RemoteOutlineCache,
) : PoseRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val bundleLock = Mutex()
    private var bundle: PoseCatalog? = null

    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("poses") },
    )

    /**
     * Remote catalog when Remote Config has one, else the offline bundle. A remote JSON
     * that fails to parse (a bad paste in the console) falls back to the bundle instead
     * of breaking the app. Nothing is emitted while a first-launch fetch is still running,
     * so screens keep their loading state until real poses or the bundle are ready.
     */
    override fun getCatalogStream(): Flow<PoseCatalog> = remoteCatalog.state
        .filterNot { it == RemoteCatalogState.Loading }
        .map { state -> (state as? RemoteCatalogState.Loaded)?.json?.let(::parseRemote) ?: getBundle() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    override suspend fun getCatalog(): PoseCatalog = getCatalogStream().first()

    private fun parseRemote(raw: String): PoseCatalog? = try {
        json.decodeFromString<CatalogDto>(raw).toDomain(photoFiles = emptySet(), isRemote = true)
            .takeIf { it.poses.isNotEmpty() }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** The few poses shipped in the app, so it never looks empty offline. */
    private suspend fun getBundle(): PoseCatalog = bundleLock.withLock {
        bundle ?: withContext(Dispatchers.IO) {
            try {
                val text = context.assets.open(CATALOG_ASSET).bufferedReader().use { it.readText() }
                val photoFiles = context.assets.list(IMAGES_ASSET_DIR).orEmpty().toSet()
                json.decodeFromString<CatalogDto>(text).toDomain(photoFiles, isRemote = false)
            } catch (e: IOException) {
                throw StorageException(e)
            } catch (e: SerializationException) {
                throw StorageException(e)
            }
        }.also { bundle = it }
    }

    override suspend fun getPose(poseId: String): Pose? = getCatalog().poses.firstOrNull { it.id == poseId }

    override suspend fun getOutline(outlinePath: String): PoseOutline? = withContext(Dispatchers.IO) {
        try {
            val text = when {
                outlinePath.startsWith("https://") -> remoteOutlines.get(outlinePath) ?: return@withContext null
                else -> context.assets.open(outlinePath).bufferedReader().use { it.readText() }
            }
            json.decodeFromString<OutlineDto>(text).toDomain()
        } catch (_: FileNotFoundException) {
            // Not generated yet: an expected business state, shown as "guide coming soon".
            null
        } catch (e: IOException) {
            throw StorageException(e)
        } catch (e: SerializationException) {
            throw StorageException(e)
        }
    }

    override fun getSavedPoseIdsStream(): Flow<Set<String>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[SavedIds] ?: emptySet() }

    override suspend fun toggleSaved(poseId: String) {
        try {
            store.edit { prefs ->
                val current = prefs[SavedIds] ?: emptySet()
                prefs[SavedIds] = if (poseId in current) current - poseId else current + poseId
            }
        } catch (e: IOException) {
            throw StorageException(e)
        }
    }

    private companion object {
        const val CATALOG_ASSET = "poses/poses.json"
        const val IMAGES_ASSET_DIR = "poses/images"
        val SavedIds = stringSetPreferencesKey("saved_pose_ids")
    }
}

package com.posely.data.photos.data.repository

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.posely.core.error.StorageException
import com.posely.data.photos.domain.model.SavedPhoto
import com.posely.data.photos.domain.repository.PhotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures live in a private cache folder until the user decides. Saved photos
 * go into the shared gallery under Pictures/Posely; My Photos keeps only their
 * gallery addresses, so a photo is never stored twice.
 */
@Single(binds = [PhotoRepository::class])
internal class DefaultPhotoRepository(private val context: Context) : PhotoRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("photos") },
    )
    private val capturesDir: File get() = File(context.cacheDir, "captures").apply { mkdirs() }

    override fun createCaptureFile(): String {
        // Captures nobody saved or retook (app killed mid-review) are cleared after an hour;
        // a recent one may still be on the preview screen.
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        capturesDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        return File(capturesDir, "capture_${System.currentTimeMillis()}.jpg").absolutePath
    }

    override suspend fun discardCapture(path: String) {
        withContext(Dispatchers.IO) { File(path).delete() }
    }

    override suspend fun saveCapture(path: String): SavedPhoto = withContext(Dispatchers.IO) {
        val source = File(path)
        val now = System.currentTimeMillis()
        val name = "Posely_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) insertScoped(source, name) else insertLegacy(source, name)
        source.delete()
        val photo = SavedPhoto(uri.toString(), now)
        store.edit { prefs -> prefs[PhotosKey] = encode(listOf(photo.toDto()) + decode(prefs[PhotosKey])) }
        photo
    }

    /** Android 10+: the gallery owns the file; no storage permission needed. */
    private fun insertScoped(source: File, name: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Posely")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw StorageException(IOException("gallery refused the new photo"))
        try {
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                ?: throw IOException("could not open the gallery file")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw StorageException(e)
        }
        return uri
    }

    /** Android 8 and 9: write into the public Pictures/Posely folder (needs the storage permission), then register it. */
    @Suppress("DEPRECATION")
    private fun insertLegacy(source: File, name: String): Uri {
        if (context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            throw StorageException(IOException("storage permission not granted"))
        }
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Posely")
        val target = File(dir, "$name.jpg")
        try {
            if (!dir.exists() && !dir.mkdirs()) throw IOException("could not create the Posely folder")
            source.copyTo(target, overwrite = true)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.jpg")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.DATA, target.absolutePath)
            }
            return context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("gallery refused the new photo")
        } catch (e: IOException) {
            target.delete()
            throw StorageException(e)
        }
    }

    override fun getPhotosStream(): Flow<List<SavedPhoto>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> decode(prefs[PhotosKey]).map { it.toDomain() }.filter { exists(it.uri) } }
        .flowOn(Dispatchers.IO)

    override suspend fun deletePhoto(uri: String) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.delete(Uri.parse(uri), null, null)
            } catch (_: SecurityException) {
                // Not ours any more (e.g. after a reinstall): just forget it.
            }
            store.edit { prefs -> prefs[PhotosKey] = encode(decode(prefs[PhotosKey]).filterNot { it.uri == uri }) }
        }
    }

    /** False when the user deleted the photo from their gallery, or it is no longer readable. */
    private fun exists(uri: String): Boolean = try {
        context.contentResolver.query(Uri.parse(uri), arrayOf(MediaStore.MediaColumns._ID), null, null, null)
            ?.use { it.count > 0 } ?: false
    } catch (_: SecurityException) {
        false
    }

    private fun decode(raw: String?): List<SavedPhotoDto> = try {
        if (raw.isNullOrEmpty()) emptyList() else json.decodeFromString(raw)
    } catch (_: SerializationException) {
        emptyList()
    }

    private fun encode(list: List<SavedPhotoDto>): String = json.encodeToString(list)

    private companion object {
        val PhotosKey = stringPreferencesKey("saved_photos")
    }
}

@Serializable
private data class SavedPhotoDto(val uri: String, val takenAt: Long)

private fun SavedPhotoDto.toDomain() = SavedPhoto(uri, takenAt)

private fun SavedPhoto.toDto() = SavedPhotoDto(uri, takenAtMillis)

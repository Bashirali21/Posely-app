package com.posely.data.poses.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Outline JSON files from the pose library online. Each URL is downloaded once and
 * kept in the app's files, so a guide opened before still works offline. Outline
 * URLs are per file and never change content, so the copy never goes stale.
 */
@Single
internal class RemoteOutlineCache(context: Context) {

    private val dir = File(context.filesDir, "remote_outlines")

    /** The outline text, from the phone if saved before, otherwise downloaded; null when offline and not saved. */
    suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        val file = File(dir, sha1(url) + ".json")
        if (file.exists()) return@withContext file.readText()
        try {
            val text = download(url)
            dir.mkdirs()
            // Write then rename, so a half-written file is never read as an outline.
            val tmp = File(dir, file.name + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(file)
            text
        } catch (_: IOException) {
            null
        }
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun sha1(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val TIMEOUT_MS = 15_000
    }
}

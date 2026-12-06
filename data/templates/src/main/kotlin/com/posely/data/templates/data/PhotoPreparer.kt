package com.posely.data.templates.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import org.koin.core.annotation.Single
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Turns a photo the user picked into a small upright JPEG for upload: longest side at most
 * [MAX_SIDE_PX], EXIF turn applied, well under the server's 3 MB limit. Nothing is written to disk.
 */
@Single
internal class PhotoPreparer(private val context: Context) {

    fun prepare(uri: String): ByteArray? = try {
        val address = Uri.parse(uri)
        val rawBytes = openStream(address)?.use { it.readBytes() } ?: return null
        if (rawBytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(maxOf(bounds.outWidth, bounds.outHeight))
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, options)
            val orientation = try {
                ExifInterface(ByteArrayInputStream(rawBytes)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            decoded?.let { encode(upright(it, orientation)) }
        }
    } catch (_: Exception) {
        null
    }

    private fun openStream(address: Uri) = when {
        address.scheme == "asset" -> context.assets.open(address.path!!.trimStart('/'))
        address.scheme == "file" && address.path?.startsWith("/android_asset/") == true ->
            context.assets.open(address.path!!.removePrefix("/android_asset/"))
        else -> context.contentResolver.openInputStream(address)
    }

    private fun sampleSize(longSide: Int): Int {
        var sample = 1
        while (longSide / (sample * 2) >= MAX_SIDE_PX) sample *= 2
        return sample
    }

    private fun upright(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        val longSide = maxOf(source.width, source.height)
        if (longSide > MAX_SIDE_PX) {
            val scale = MAX_SIDE_PX.toFloat() / longSide
            matrix.postScale(scale, scale)
        }
        return if (matrix.isIdentity) source else Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun encode(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        return out.toByteArray()
    }

    private companion object {
        const val MAX_SIDE_PX = 1280
        const val JPEG_QUALITY = 88
    }
}

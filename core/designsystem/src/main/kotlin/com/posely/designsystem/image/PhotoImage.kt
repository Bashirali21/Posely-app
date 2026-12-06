package com.posely.designsystem.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Loads a photo the user took: a private file path (`/…`) or a gallery address
 * (`content://…`). Camera files are stored sideways with the turn written in
 * their EXIF data, so the rotation and mirroring are applied here.
 * Emits null while loading or when the photo is gone.
 */
@Composable
fun rememberPhotoImage(source: String?, maxSidePx: Int = 1440): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, source, maxSidePx) {
        value = if (source == null) null else withContext(Dispatchers.IO) { decodePhoto(context, source, maxSidePx) }
    }
    return bitmap
}

/** A user photo, upright, filling its box, with a placeholder while it loads. */
@Composable
fun PhotoImage(
    source: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxSidePx: Int = 1440,
) {
    val image = rememberPhotoImage(source, maxSidePx)
    if (image != null) {
        Image(bitmap = image, contentDescription = contentDescription, contentScale = contentScale, modifier = modifier)
    } else {
        ImagePlaceholder(modifier)
    }
}

private fun openPhoto(context: Context, source: String): InputStream? = when {
    source.startsWith("asset:///") -> try { context.assets.open(source.removePrefix("asset:///")) } catch (_: Exception) { null }
    source.startsWith("asset://") -> try { context.assets.open(source.removePrefix("asset://")) } catch (_: Exception) { null }
    source.startsWith("file:///android_asset/") -> try { context.assets.open(source.removePrefix("file:///android_asset/")) } catch (_: Exception) { null }
    source.startsWith("content://") -> try { context.contentResolver.openInputStream(Uri.parse(source)) } catch (_: Exception) { null }
    else -> try { File(source).inputStream() } catch (_: Exception) { null }
}

private fun decodePhoto(context: Context, source: String, maxSidePx: Int): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openPhoto(context, source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSidePx) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = openPhoto(context, source)?.use { BitmapFactory.decodeStream(it, null, options) }
    val orientation = openPhoto(context, source)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    raw?.let { upright(it, orientation) }?.asImageBitmap()
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}

private fun upright(bitmap: Bitmap, orientation: Int): Bitmap {
    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
}

package com.posely.designsystem.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Dimension
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Loads a pose image: an online URL from the remote catalog (through Coil, with
 * its disk cache, so it works offline once seen), a bundled asset
 * (`poses/images/x.webp`) or an absolute file path (imported poses),
 * downsampled to about [maxWidthPx]. Emits null while loading or when the image
 * can't be had, so callers show their placeholder instead.
 */
@Composable
fun rememberPoseImage(path: String?, maxWidthPx: Int = 640): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, maxWidthPx) {
        value = when {
            path == null -> null
            path.isRemote() -> loadRemote(context, path, maxWidthPx)
            else -> withContext(Dispatchers.IO) { decode(context, path, maxWidthPx) }
        }
    }
    return bitmap
}

/** Shows a pose photo cropped to fill, with a placeholder until it loads. Online photos fade in. */
@Composable
fun PoseImage(path: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        if (path != null && path.isRemote()) {
            // The placeholder sits underneath until Coil reports the photo is in.
            var loaded by remember(path) { mutableStateOf(false) }
            if (!loaded) ImagePlaceholder(Modifier.fillMaxSize())
            AsyncImage(
                model = path,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val image = rememberPoseImage(path)
            if (image != null) {
                Image(bitmap = image, contentDescription = contentDescription, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                ImagePlaceholder(Modifier.fillMaxSize())
            }
        }
    }
}

private fun String.isRemote() = startsWith("https://")

/** Through the app's shared Coil loader, so the image comes from its memory or disk cache when it can. */
private suspend fun loadRemote(context: Context, url: String, maxWidthPx: Int): ImageBitmap? {
    val request = ImageRequest.Builder(context)
        .data(url)
        .size(Size(Dimension(maxWidthPx), Dimension.Undefined))
        // Software bitmaps: the ghost is drawn onto a Canvas with alpha.
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request)
    return (result as? SuccessResult)?.image?.toBitmap()?.asImageBitmap()
}

private fun open(context: Context, path: String): InputStream =
    if (path.startsWith("/")) File(path).inputStream() else context.assets.open(path)

private fun decode(context: Context, path: String, maxWidthPx: Int): ImageBitmap? {
    // A missing asset is an expected state (images not generated yet), not an error.
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(context, path).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidthPx) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        open(context, path).use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
    } catch (_: IOException) {
        null
    }
}

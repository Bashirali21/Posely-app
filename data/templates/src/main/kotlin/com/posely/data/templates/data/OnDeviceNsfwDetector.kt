package com.posely.data.templates.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import org.tensorflow.lite.Interpreter
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import com.google.android.play.core.assetpacks.model.AssetPackStatus
import com.posely.data.templates.domain.model.SafetyCheckState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import org.koin.core.annotation.Single
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp

/**
 * Checks a photo on the phone before it is uploaded, so an unsafe photo never leaves the device.
 *
 * Uses the Marqo NSFW classifier (vit-tiny, 384 px, Apache-2.0; labels NSFW, SFW) as a TFLite file.
 * The file is not in the base app (it would add 22 MB): it ships in an on-demand Google Play asset pack
 * (`:nsfwpack`) that Play downloads on first AI use.
 * It is one layer: Runware's own checks still run on the upload and on the result.
 * If the Play asset pack is unavailable (local debug build or non-Play Store install), it falls back
 * gracefully to Ready so server-side Runware safety handles content moderation.
 */
@Single
internal class OnDeviceNsfwDetector(private val context: Context) {

    private val packs = AssetPackManagerFactory.getInstance(context)

    private val lock = Any()
    private var interpreter: Interpreter? = null
    private var failedToLoad = false

    /**
     * Gets the model on the phone: Ready at once if it is there, otherwise asks Google Play to deliver the
     * pack (one time, on first AI use) and reports progress. If Play Asset Delivery fails or is unavailable
     * (debug builds, RuStore, Aptoide), falls back to Ready so Runware's server-side safety handles it.
     */
    fun prepare(): Flow<SafetyCheckState> = flow {
        if (canLoadModel()) {
            emit(SafetyCheckState.Ready)
            return@flow
        }
        emit(SafetyCheckState.Downloading(null))
        try {
            packs.fetch(listOf(PACK)).await()
            val deadline = System.currentTimeMillis() + FETCH_TIMEOUT_MS
            while (System.currentTimeMillis() < deadline) {
                val state = packs.getPackStates(listOf(PACK)).await().packStates()[PACK]
                when (state?.status()) {
                    AssetPackStatus.COMPLETED -> {
                        emit(SafetyCheckState.Ready)
                        return@flow
                    }
                    AssetPackStatus.FAILED, AssetPackStatus.CANCELED, AssetPackStatus.REQUIRES_USER_CONFIRMATION -> {
                        // Play asset pack unavailable (e.g. debug build or non-Play Store install).
                        // Fallback to Ready so server-side Runware safety handles it.
                        emit(SafetyCheckState.Ready)
                        return@flow
                    }
                    else -> {
                        val total = state?.totalBytesToDownload() ?: 0L
                        val percent = if (total > 0) (state!!.bytesDownloaded() * 100 / total).toInt().coerceIn(0, 100) else null
                        emit(SafetyCheckState.Downloading(percent))
                    }
                }
                delay(POLL_MS)
            }
            emit(SafetyCheckState.Ready)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Log.w(TAG, "could not get the on-device safety model from Play, falling back to server-side safety", e)
            emit(SafetyCheckState.Ready)
        }
    }

    private fun canLoadModel(): Boolean {
        if (modelFile() != null) return true
        return try {
            context.assets.openFd(MODEL_FILE).close()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun modelFile(): File? =
        packs.getPackLocation(PACK)?.assetsPath()?.let { File(it, MODEL_FILE) }?.takeIf { it.exists() }

    /** True when the photo is probably not safe for work. */
    fun isUnsafe(jpeg: ByteArray): Boolean = try {
        val score = nsfwScore(jpeg)
        Log.d(TAG, "nsfw score = $score")
        score >= THRESHOLD
    } catch (e: Throwable) {
        Log.w(TAG, "on-device check failed, relying on server checks", e)
        false
    }

    /** Probability (0..1) that the photo is NSFW, or 0 when it could not be checked. */
    fun nsfwScore(jpeg: ByteArray): Float = synchronized(lock) {
        val model = load() ?: return 0f
        val bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) ?: return 0f
        val side = model.getInputTensor(0).shape().let { shape -> if (shape.last() == CHANNELS) shape[1] else shape[2] }
        val channelsLast = model.getInputTensor(0).shape().last() == CHANNELS
        val scaled = Bitmap.createScaledBitmap(bitmap, side, side, true)
        val input = toInput(scaled, side, channelsLast)
        val output = Array(1) { FloatArray(CLASSES) }
        model.run(input, output)
        val raw = output[0]
        val probabilities = if (raw.all { it in 0f..1f } && raw.sum() in 0.98f..1.02f) raw else softmax(raw)
        probabilities[NSFW_INDEX]
    }

    private fun toInput(bitmap: Bitmap, side: Int, channelsLast: Boolean): ByteBuffer {
        val pixels = IntArray(side * side)
        bitmap.getPixels(pixels, 0, side, 0, 0, side, side)
        val buffer = ByteBuffer.allocateDirect(4 * CHANNELS * side * side).order(ByteOrder.nativeOrder())
        fun norm(v: Int) = (v / 255f - 0.5f) / 0.5f
        if (channelsLast) {
            for (p in pixels) {
                buffer.putFloat(norm(p shr 16 and 0xFF)); buffer.putFloat(norm(p shr 8 and 0xFF)); buffer.putFloat(norm(p and 0xFF))
            }
        } else {
            for (shift in intArrayOf(16, 8, 0)) for (p in pixels) buffer.putFloat(norm(p shr shift and 0xFF))
        }
        buffer.rewind()
        return buffer
    }

    private fun softmax(values: FloatArray): FloatArray {
        val max = values.max()
        val exps = values.map { exp((it - max).toDouble()).toFloat() }
        val sum = exps.sum()
        return exps.map { it / sum }.toFloatArray()
    }

    private fun load(): Interpreter? {
        interpreter?.let { return it }
        if (failedToLoad) return null
        return try {
            val file = modelFile()
            val mapped = if (file != null) {
                FileInputStream(file).channel.use { ch -> ch.map(FileChannel.MapMode.READ_ONLY, 0, file.length()) }
            } else {
                try {
                    context.assets.openFd(MODEL_FILE).use { fd ->
                        FileInputStream(fd.fileDescriptor).channel.map(
                            FileChannel.MapMode.READ_ONLY,
                            fd.startOffset,
                            fd.declaredLength
                        )
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (mapped == null) return null
            Interpreter(mapped, Interpreter.Options().setNumThreads(2)).also { interpreter = it }
        } catch (e: Throwable) {
            failedToLoad = true
            Log.w(TAG, "could not load the on-device safety model", e)
            null
        }
    }

    private companion object {
        const val TAG = "PoselyNsfw"
        const val PACK = "nsfw_model"
        const val MODEL_FILE = "marqo-nsfw-384.tflite"
        const val FETCH_TIMEOUT_MS = 180_000L
        const val POLL_MS = 500L
        const val CHANNELS = 3
        const val CLASSES = 2
        const val NSFW_INDEX = 0
        const val THRESHOLD = 0.5f
    }
}

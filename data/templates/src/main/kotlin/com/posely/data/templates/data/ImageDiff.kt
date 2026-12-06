package com.posely.data.templates.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.abs

/**
 * Detects a result that is the input photo handed back unchanged (an image-to-image model sometimes does that).
 * Both pictures are shrunk to a tiny colour thumbnail and compared pixel by pixel, so a black-and-white or
 * recoloured version of the same photo still counts as changed.
 */
internal object ImageDiff {
    private const val W = 24
    private const val H = 32

    /** Mean absolute difference per colour channel (0..255) below which two pictures count as the same. */
    const val SAME_BELOW = 6.0

    fun nearlyIdentical(output: ByteArray, input: ByteArray): Boolean = try {
        val a = thumbnail(output)
        val b = thumbnail(input)
        if (a == null || b == null) false else meanAbsDiff(a, b) < SAME_BELOW
    } catch (_: Exception) {
        false
    }

    private fun thumbnail(bytes: ByteArray): IntArray? {
        val full = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val small = Bitmap.createScaledBitmap(full, W, H, true)
        return IntArray(W * H).also { small.getPixels(it, 0, W, 0, 0, W, H) }
    }

    /** Pure function (unit tested): mean absolute red, green and blue difference of two equal-size ARGB arrays. */
    fun meanAbsDiff(a: IntArray, b: IntArray): Double {
        require(a.size == b.size)
        var sum = 0L
        for (i in a.indices) {
            sum += abs(((a[i] shr 16) and 0xFF) - ((b[i] shr 16) and 0xFF))
            sum += abs(((a[i] shr 8) and 0xFF) - ((b[i] shr 8) and 0xFF))
            sum += abs((a[i] and 0xFF) - (b[i] and 0xFF))
        }
        return sum.toDouble() / (a.size * 3)
    }
}

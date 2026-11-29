package com.posely.designsystem.sketch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.posely.designsystem.theme.Posely

/** A handwritten hint pinned next to a normalised point of the outline. */
@Immutable
data class SketchHint(val text: String, val x: Float, val y: Float)

/**
 * Huawei-style pose guide: one smooth white line with a soft dark halo so it
 * reads on bright and dark scenes, optional inner lines, and handwritten hints.
 *
 * The outline keeps the source photo's aspect ratio ([sourceAspect] = w / h)
 * and is fitted inside the available box.
 *
 * [ghost] is an optional see-through cut-out of the person, cropped exactly like
 * the outline; it is drawn under the line at [ghostAlpha] and fades in with it.
 */
@Composable
fun SketchOutline(
    outline: List<SketchPathData>,
    inner: List<SketchPathData>,
    sourceAspect: Float,
    modifier: Modifier = Modifier,
    hints: List<SketchHint> = emptyList(),
    lineColor: Color = Color.White,
    haloColor: Color = Color.Black.copy(alpha = 0.32f),
    lineAlpha: Float = 1f,
    lineWidth: Dp = 3.dp,
    showHints: Boolean = true,
    mirrored: Boolean = false,
    drawProgress: Float = 1f,
    ghost: ImageBitmap? = null,
    ghostAlpha: Float = 0.6f,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        val aspect = sourceAspect.coerceIn(0.2f, 5f)
        // Fit the source frame inside the box without cropping.
        val (w, h) = if (boxW / boxH > aspect) (boxH * aspect) to boxH else boxW to (boxW / aspect)
        val left = (boxW - w) / 2f
        val top = (boxH - h) / 2f
        val strokePx = with(density) { lineWidth.toPx() }

        val outlinePaths = remember(outline, w, h, mirrored) { outline.map { it.toPath(left, top, w, h, mirrored) } }
        val innerPaths = remember(inner, w, h, mirrored) { inner.map { it.toPath(left, top, w, h, mirrored) } }

        // Draw-on reveal: trace a growing part of each line, as if sketched live.
        val visibleOutline = remember(outlinePaths, drawProgress) { outlinePaths.map { it.partial(drawProgress) } }
        val visibleInner = remember(innerPaths, drawProgress) { innerPaths.map { it.partial(drawProgress) } }
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (ghost != null) {
                // Same fitted box as the line, so the body and its edge line up exactly.
                val dstOffset = IntOffset(left.roundToInt(), top.roundToInt())
                val dstSize = IntSize(w.roundToInt(), h.roundToInt())
                val fade = ghostAlpha * drawProgress
                if (mirrored) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(left + w / 2f, top + h / 2f)) {
                        drawImage(ghost, dstOffset = dstOffset, dstSize = dstSize, alpha = fade, filterQuality = FilterQuality.Medium)
                    }
                } else {
                    drawImage(ghost, dstOffset = dstOffset, dstSize = dstSize, alpha = fade, filterQuality = FilterQuality.Medium)
                }
            }
            val halo = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val line = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val innerLine = Stroke(width = strokePx * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (p in visibleOutline) drawPath(p, haloColor, alpha = lineAlpha, style = halo)
            for (p in visibleInner) drawPath(p, haloColor, alpha = lineAlpha, style = halo)
            for (p in visibleOutline) drawPath(p, lineColor, alpha = lineAlpha, style = line)
            for (p in visibleInner) drawPath(p, lineColor, alpha = lineAlpha, style = innerLine)
        }

        // Hints pop in once most of the line is drawn.
        val hintReveal = ((drawProgress - 0.7f) / 0.3f).coerceIn(0f, 1f)
        if (showHints && hints.isNotEmpty() && hintReveal > 0f) {
            val gap = with(density) { 10.dp.toPx() }
            val style = Posely.type.hand.copy(
                color = lineColor,
                shadow = Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 2f), blurRadius = 6f),
            )
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    hints.forEach { hint ->
                        Text(
                            text = hint.text,
                            style = style,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = -6f
                                alpha = lineAlpha.coerceAtLeast(0.35f) * hintReveal
                                val s = 0.8f + 0.2f * hintReveal
                                scaleX = s
                                scaleY = s
                            },
                        )
                    }
                },
            ) { measurables, c ->
                val maxHintWidth = (c.maxWidth * 0.45f).toInt().coerceAtLeast(1)
                val placeables = measurables.map { it.measure(Constraints(maxWidth = maxHintWidth)) }
                layout(c.maxWidth, c.maxHeight) {
                    placeables.forEachIndexed { i, pl ->
                        val hint = hints[i]
                        val hx = if (mirrored) 1f - hint.x else hint.x
                        val ax = left + hx * w
                        val ay = top + hint.y * h
                        // Hints sit on the outer side of the body so they never cover it.
                        val px = if (hx < 0.5f) ax - pl.width - gap else ax + gap
                        val clampedX = px.coerceIn(0f, (c.maxWidth - pl.width).toFloat().coerceAtLeast(0f))
                        val clampedY = (ay - pl.height / 2f).coerceIn(0f, (c.maxHeight - pl.height).toFloat().coerceAtLeast(0f))
                        pl.place(clampedX.toInt(), clampedY.toInt())
                    }
                }
            }
        }
    }
}

/** The first [fraction] of this path's length, or the path itself when complete. */
private fun Path.partial(fraction: Float): Path {
    if (fraction >= 1f) return this
    val measure = PathMeasure()
    measure.setPath(this, false)
    val out = Path()
    if (fraction <= 0f) return out
    measure.getSegment(0f, measure.length * fraction, out, true)
    return out
}

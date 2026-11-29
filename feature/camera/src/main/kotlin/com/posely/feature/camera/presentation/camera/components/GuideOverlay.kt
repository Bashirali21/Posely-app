package com.posely.feature.camera.presentation.camera.components

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.sketch.SketchOutline
import com.posely.feature.camera.presentation.camera.model.GuideUiModel

/**
 * The live guide. Pinch scales it, drag moves it; strength fades ghost, line and hints.
 * Scale and offset are ephemeral visuals owned by the screen.
 */
@Composable
internal fun GuideOverlay(
    guide: GuideUiModel,
    strength: Float,
    mirrored: Boolean,
    scale: Float,
    offset: Offset,
    drawProgress: Float,
    onTransform: (zoom: Float, pan: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ -> onTransform(zoom, pan) }
            },
    ) {
        // Light see-through ghost of the model with a thin line on top. Without a
        // ghost (not generated yet) the line keeps its full weight.
        val ghost = rememberPoseImage(guide.ghostPath, maxWidthPx = 540)
        SketchOutline(
            outline = guide.outline,
            inner = guide.inner,
            sourceAspect = guide.aspect,
            hints = guide.hints,
            lineAlpha = strength,
            lineWidth = if (ghost != null) 1.8.dp else 3.dp,
            haloColor = Color.Black.copy(alpha = if (ghost != null) 0.18f else 0.32f),
            mirrored = mirrored,
            drawProgress = drawProgress,
            ghost = ghost,
            ghostAlpha = 0.62f * strength,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}

package com.posely.designsystem.image

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.posely.designsystem.sketch.SampleSketch
import com.posely.designsystem.sketch.SketchOutline
import com.posely.designsystem.theme.Posely

/**
 * Shown while a photo loads: a soft lilac block that gently breathes, with a faint
 * pose sketch in it, so cards never look empty or broken.
 */
@Composable
fun ImagePlaceholder(modifier: Modifier = Modifier) {
    val colors = Posely.colors
    val pulse by rememberInfiniteTransition(label = "placeholder").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        modifier = modifier
            .graphicsLayer { alpha = pulse }
            .background(colors.lilac.copy(alpha = 0.55f)),
    ) {
        SketchOutline(
            outline = listOf(SampleSketch.outline),
            inner = emptyList(),
            sourceAspect = SampleSketch.ASPECT,
            lineColor = colors.ink.copy(alpha = 0.18f),
            haloColor = Color.Transparent,
            lineWidth = 2.dp,
            modifier = Modifier.fillMaxSize().padding(18.dp),
        )
    }
}

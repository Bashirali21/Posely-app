package com.posely.feature.home.presentation.home.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.sketch.SampleSketch
import com.posely.designsystem.sketch.SketchOutline
import com.posely.designsystem.theme.Posely
import kotlin.math.sin

/**
 * First-launch wait while the pose catalog downloads, in the splash's style: the
 * yellow sticker sways and keeps sketching a pose, category stickers float around
 * it and three dots bounce under the text. Loops until the poses (or the offline
 * ones) are ready.
 */
@Composable
internal fun HomeLoading(modifier: Modifier = Modifier) {
    val colors = Posely.colors
    val loop = rememberInfiniteTransition(label = "homeLoading")
    // Draw the pose, hold it, then wipe it away and start again.
    val sketch by loop.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 2200
                0f at 0
                1f at 1200 using FastOutSlowInEasing
                1f at 1900
                0f at 2200
            },
        ),
        label = "sketch",
    )
    val sway by loop.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sway",
    )
    val bob by loop.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(550, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val phase by loop.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "phase",
    )

    Box(modifier = modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(contentAlignment = Alignment.Center) {
                FloatTag(stringResource(R.string.splash_tag_mirror), colors.pink, phase, 0f, x = (-104).dp, y = (-70).dp, tilt = -10f)
                FloatTag(stringResource(R.string.splash_tag_cafe), colors.orange, phase, 2.1f, x = 112.dp, y = (-24).dp, tilt = 8f)
                FloatTag(stringResource(R.string.splash_tag_night), colors.lilac, phase, 4.2f, x = (-88).dp, y = 92.dp, tilt = 6f)
                StickerCard(
                    modifier = Modifier
                        .size(width = 150.dp, height = 186.dp)
                        .graphicsLayer {
                            scaleX = bob
                            scaleY = bob
                            rotationZ = sway
                        },
                    color = colors.yellow,
                    cornerRadius = 30.dp,
                    shadowOffset = 7.dp,
                ) {
                    SketchOutline(
                        outline = listOf(SampleSketch.outline),
                        inner = emptyList(),
                        sourceAspect = SampleSketch.ASPECT,
                        lineColor = colors.onSticker,
                        haloColor = Color.Transparent,
                        lineWidth = 3.dp,
                        drawProgress = sketch,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.home_loading_title),
                style = Posely.type.headline,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Text(
                text = stringResource(R.string.home_loading_body),
                style = Posely.type.body,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 40.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(colors.pink, colors.yellow, colors.lilac).forEachIndexed { i, c ->
                    val lift = sin(phase * 2 - i * 0.9f).coerceAtLeast(0f)
                    Box(
                        Modifier
                            .offset(y = (-8).dp * lift)
                            .size(10.dp)
                            .background(c, CircleShape),
                    )
                }
            }
        }
    }
}

/** A category sticker that drifts gently around the main sticker. */
@Composable
private fun FloatTag(text: String, color: Color, phase: Float, shift: Float, x: Dp, y: Dp, tilt: Float) {
    val wave = sin(phase + shift)
    StickerTag(
        text = text,
        color = color,
        rotation = tilt + wave * 4f,
        modifier = Modifier.offset(x = x, y = y + 6.dp * wave),
    )
}

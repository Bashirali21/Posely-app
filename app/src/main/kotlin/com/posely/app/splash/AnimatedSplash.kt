package com.posely.app.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The launch moment, picking up where the system splash (the yellow sticker icon)
 * leaves off: the sticker bounces in, a pose outline sketches itself inside it,
 * the wordmark and tagline spring up and category stickers pop in around it.
 * About 1.8 s, then it fades into the app and calls [onFinished].
 */
@Composable
fun AnimatedSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Posely.colors
    val finish by rememberUpdatedState(onFinished)

    val stickerScale = remember { Animatable(0.72f) }
    val stickerTilt = remember { Animatable(0f) }
    val sketch = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val tags = remember { List(3) { Animatable(0f) } }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { stickerScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
            launch { stickerTilt.animateTo(-6f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow)) }
            launch {
                delay(120)
                sketch.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
            }
            launch {
                delay(420)
                title.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                delay(640)
                tagline.animateTo(1f, tween(durationMillis = 380))
            }
            tags.forEachIndexed { i, tag ->
                launch {
                    delay(560L + i * 110L)
                    tag.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium))
                }
            }
        }
        delay(520)
        exit.animateTo(1f, tween(durationMillis = 260))
        finish()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                val s = 1f + 0.06f * exit.value
                scaleX = s
                scaleY = s
            }
            .background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(contentAlignment = Alignment.Center) {
                PopTag(stringResource(R.string.splash_tag_mirror), colors.pink, tags[0].value, x = (-104).dp, y = (-70).dp, tilt = -10f)
                PopTag(stringResource(R.string.splash_tag_cafe), colors.orange, tags[1].value, x = 112.dp, y = (-24).dp, tilt = 8f)
                PopTag(stringResource(R.string.splash_tag_night), colors.lilac, tags[2].value, x = (-88).dp, y = 92.dp, tilt = 6f)
                StickerCard(
                    modifier = Modifier
                        .size(width = 150.dp, height = 186.dp)
                        .graphicsLayer {
                            scaleX = stickerScale.value
                            scaleY = stickerScale.value
                            rotationZ = stickerTilt.value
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
                        drawProgress = sketch.value,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = Posely.type.display,
                color = colors.ink,
                modifier = Modifier.graphicsLayer {
                    alpha = title.value.coerceIn(0f, 1f)
                    translationY = (1f - title.value) * 60f
                },
            )
            Text(
                text = stringResource(R.string.onboarding_1_title),
                style = Posely.type.body,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 40.dp)
                    .graphicsLayer { alpha = tagline.value },
            )
        }
    }
}

/** A category sticker that springs out from behind the main sticker. */
@Composable
private fun PopTag(text: String, color: Color, progress: Float, x: Dp, y: Dp, tilt: Float) {
    StickerTag(
        text = text,
        color = color,
        rotation = tilt,
        modifier = Modifier
            .offset(x = x * progress, y = y * progress)
            .graphicsLayer {
                scaleX = progress
                scaleY = progress
                alpha = progress.coerceIn(0f, 1f)
            },
    )
}

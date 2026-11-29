package com.posely.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Sticker Pop motion: short, springy, and only where it explains something.
 * Android's "Remove animations" setting scales these to zero automatically.
 */
object StickerMotion {
    /** Press feedback: the sticker squishes like it is being pushed onto paper. */
    const val PRESSED_SCALE = 0.95f

    /** Delay between items in a staggered entrance, capped so long lists stay quick. */
    const val STAGGER_MS = 45L
    const val MAX_STAGGERED_ITEMS = 10

    val bouncy = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
    val snappy = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
}

/** Scale that follows the press state of [interactionSource]. */
@Composable
fun rememberPressScale(interactionSource: InteractionSource): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) StickerMotion.PRESSED_SCALE else 1f,
        animationSpec = if (pressed) StickerMotion.snappy else StickerMotion.bouncy,
        label = "pressScale",
    )
}

/**
 * Entrance progress 0..1 for the [index]-th sticker in a list: it drops in once,
 * then stays put (also after scrolling away and back, via saved state).
 */
@Composable
fun rememberStickerEntrance(index: Int): State<Float> {
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!played) {
            delay(StickerMotion.STAGGER_MS * index.coerceAtMost(StickerMotion.MAX_STAGGERED_ITEMS))
            progress.animateTo(1f, StickerMotion.bouncy)
            played = true
        }
    }
    return progress.asState()
}

/** Applies an entrance: drops from slightly above, scales up and settles its tilt. */
fun Modifier.stickerEntrance(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p.coerceIn(0f, 1f)
    val s = 0.85f + 0.15f * p
    scaleX = s
    scaleY = s
    translationY = (1f - p) * -24.dp2px(density)
    rotationZ = (1f - p) * 6f
}

private fun Int.dp2px(density: Float): Float = this * density

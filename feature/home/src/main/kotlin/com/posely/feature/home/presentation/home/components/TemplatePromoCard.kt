package com.posely.feature.home.presentation.home.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.image.ImagePlaceholder
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.theme.Posely
import kotlinx.coroutines.delay

/** One demo: a normal photo, the AI version of the same person, and the look's name. Bundled, so it plays offline. */
private class DemoPair(val before: String, val after: String, val label: String)

private val DEMOS = listOf(
    DemoPair("templates/demo/before_1.jpg", "templates/demo/after_1.jpg", "Old money villa"),
    DemoPair("templates/demo/before_2.jpg", "templates/demo/after_2.jpg", "Cinematic"),
    DemoPair("templates/demo/before_3.jpg", "templates/demo/after_3.jpg", "60s mod"),
)

private val CARD_MIN_HEIGHT = 160.dp
private val PHOTO_WIDTH = 120.dp
private val DIVIDER_WIDTH = 2.5.dp

/**
 * "Put yourself in any scene": a full-width card that sits between the poses. Text and a button on the left,
 * on the right a full portrait (never cropped) wiping an ordinary photo into its AI version, looping through demos.
 */
@Composable
internal fun TemplatePromoCard(onTryClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Posely.colors
    StickerCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        // The card grows with its text (long translations, big system fonts). The text row sets the height;
        // the photo layer is stretched over the same box, so no intrinsic measuring is needed.
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = CARD_MIN_HEIGHT).padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    StickerTag(text = stringResource(R.string.templates_promo_tag), color = colors.lilac, rotation = 0f)
                    Text(
                        text = stringResource(R.string.home_templates_title),
                        style = Posely.type.headline,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.templates_promo_body),
                        style = Posely.type.caption,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    StickerButton(
                        text = stringResource(R.string.templates_promo_try),
                        onClick = onTryClick,
                        height = 40.dp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Spacer(Modifier.width(PHOTO_WIDTH + DIVIDER_WIDTH))
            }
            Row(modifier = Modifier.matchParentSize()) {
                Spacer(Modifier.weight(1f))
                Box(modifier = Modifier.width(DIVIDER_WIDTH).fillMaxHeight().background(colors.outline))
                DemoReveal(modifier = Modifier.width(PHOTO_WIDTH).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun DemoReveal(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            progress.snapTo(0f)
            delay(900)
            progress.animateTo(1f, tween(durationMillis = 1600, easing = FastOutSlowInEasing))
            delay(1700)
            progress.animateTo(0f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
            delay(300)
            index = (index + 1) % DEMOS.size
            delay(450) // let the cross-fade to the next photo finish
        }
    }
    Box(modifier = modifier) {
        Crossfade(targetState = index, animationSpec = tween(400), modifier = Modifier.fillMaxSize(), label = "demo") { i ->
            RevealContent(DEMOS[i], progress = { progress.value })
        }
        MiniTag(stringResource(R.string.templates_demo_before), Posely.colors.surface, Modifier.align(Alignment.TopStart).padding(6.dp))
        MiniTag(stringResource(R.string.templates_demo_after), Posely.colors.yellow, Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
}

@Composable
private fun MiniTag(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Posely.type.caption,
        color = Posely.colors.onSticker,
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(2.dp, Posely.colors.outline, CircleShape)
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}

@Composable
private fun RevealContent(demo: DemoPair, progress: () -> Float) {
    val colors = Posely.colors
    val before = rememberPoseImage(demo.before, maxWidthPx = 480)
    val after = rememberPoseImage(demo.after, maxWidthPx = 480)
    Box(modifier = Modifier.fillMaxSize()) {
        if (before != null) {
            Image(before, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
        } else {
            ImagePlaceholder(Modifier.fillMaxSize())
        }
        if (after != null) {
            Image(
                after,
                contentDescription = demo.label,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    clipRect(left = 0f, top = 0f, right = size.width * progress(), bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                },
            )
        }
        // The slider line and its round handle follow the wipe.
        Box(
            modifier = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                val x = size.width * progress()
                drawRect(color = colors.ink, topLeft = Offset(x - 1.5.dp.toPx(), 0f), size = Size(3.dp.toPx(), size.height))
                drawCircle(color = colors.ink, radius = 15.dp.toPx(), center = Offset(x, size.height / 2))
                drawCircle(color = colors.yellow, radius = 11.dp.toPx(), center = Offset(x, size.height / 2))
            },
        )
        Text(
            text = demo.label,
            style = Posely.type.caption,
            color = colors.background,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 7.dp)
                .clip(CircleShape)
                .background(colors.ink)
                .padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

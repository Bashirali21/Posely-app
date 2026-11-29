package com.posely.feature.onboarding.presentation.intro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.sketch.SampleSketch
import com.posely.designsystem.sketch.SketchHint
import com.posely.designsystem.sketch.SketchOutline
import com.posely.designsystem.theme.Posely

/**
 * Onboarding art built from a real traced pose: page 0 shows the outline on
 * a sticker, page 1 shows it as the live-camera guide with hints.
 */
@Composable
internal fun IntroIllustration(variant: Int) {
    val colors = Posely.colors
    val asGuide = variant == 1
    StickerCard(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .aspectRatio(0.72f),
        color = if (asGuide) Color(0xFF3A3546) else colors.yellow,
        rotation = if (asGuide) 2f else -2f,
        cornerRadius = 30.dp,
        shadowOffset = 6.dp,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            SketchOutline(
                outline = listOf(SampleSketch.outline),
                inner = emptyList(),
                sourceAspect = SampleSketch.ASPECT,
                lineColor = if (asGuide) Color.White else colors.onSticker,
                haloColor = if (asGuide) Color.Black.copy(alpha = 0.3f) else Color.Transparent,
                hints = if (asGuide) {
                    listOf(
                        SketchHint("phone over face", 0.6f, 0.2f),
                        SketchHint("hand on hip", 0.22f, 0.39f),
                        SketchHint("pop one knee", 0.56f, 0.75f),
                    )
                } else {
                    emptyList()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!asGuide) {
            StickerTag(
                text = "Face Cover",
                color = colors.pink,
                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            )
        }
    }
}

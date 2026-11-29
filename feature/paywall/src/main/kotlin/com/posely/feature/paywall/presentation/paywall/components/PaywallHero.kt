package com.posely.feature.paywall.presentation.paywall.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.motion.rememberStickerEntrance
import com.posely.designsystem.motion.stickerEntrance
import com.posely.designsystem.sketch.SampleSketch
import com.posely.designsystem.sketch.SketchOutline
import com.posely.designsystem.theme.Posely

/** A fan of three tilted pose stickers, the one decorative moment on the paywall. */
@Composable
internal fun PaywallHero() {
    val colors = Posely.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(170.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(colors.pink to -8f, colors.yellow to 0f, colors.mint to 8f).forEachIndexed { i, (fill, tilt) ->
            val entrance = rememberStickerEntrance(i)
            StickerCard(
                modifier = Modifier
                    .height(if (i == 1) 170.dp else 150.dp)
                    .aspectRatio(0.7f)
                    .stickerEntrance { entrance.value },
                color = fill,
                rotation = tilt,
                contentPadding = PaddingValues(10.dp),
            ) {
                Box(Modifier.fillMaxSize()) {
                    SketchOutline(
                        outline = listOf(SampleSketch.outline),
                        inner = emptyList(),
                        sourceAspect = SampleSketch.ASPECT,
                        lineColor = colors.onSticker,
                        haloColor = Color.Transparent,
                        lineWidth = 2.dp,
                        mirrored = i == 2,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

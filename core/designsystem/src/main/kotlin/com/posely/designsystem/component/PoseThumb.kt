package com.posely.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.posely.designsystem.image.ImagePlaceholder
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.sketch.SketchOutline
import com.posely.designsystem.sketch.SketchPathData
import com.posely.designsystem.theme.Posely

/**
 * Posely's signature thumbnail: the pose photo with its traced guide line
 * drawn over it. Before a photo exists, the outline alone sits on [fill].
 */
@Composable
fun PoseThumb(
    imagePath: String?,
    outline: List<SketchPathData>,
    outlineAspect: Float,
    fill: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    showLineOnPhoto: Boolean = true,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val image = rememberPoseImage(imagePath)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(2.5.dp, Posely.colors.outline, shape),
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                // Fit, not Crop: the guide line is fitted the same way, so both stay aligned.
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            if (showLineOnPhoto && outline.isNotEmpty()) {
                SketchOutline(
                    outline = outline,
                    inner = emptyList(),
                    sourceAspect = outlineAspect,
                    lineWidth = 2.dp,
                    lineAlpha = 0.9f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else if (outline.isNotEmpty()) {
            SketchOutline(
                outline = outline,
                inner = emptyList(),
                sourceAspect = outlineAspect,
                lineColor = Posely.colors.onSticker,
                haloColor = Color.Transparent,
                lineWidth = 2.5.dp,
                modifier = Modifier.fillMaxSize().padding(8.dp),
            )
        } else {
            // Photo still loading (or not generated yet): a breathing placeholder, not an empty box.
            ImagePlaceholder(Modifier.fillMaxSize())
        }
    }
}

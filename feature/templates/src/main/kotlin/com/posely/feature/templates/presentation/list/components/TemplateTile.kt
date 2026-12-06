package com.posely.feature.templates.presentation.list.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.posely.data.templates.domain.model.Template
import com.posely.designsystem.image.ImagePlaceholder
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.theme.Posely

/**
 * One picture of the staggered contact-sheet grid: a flush tile of the given [aspect] with a hairline ink border. Neighbouring borders meet,
 * so the lines between tiles are twice [LINE]. No name, no rounding, no shadow: the picture is the whole tile.
 */
@Composable
internal fun TemplateTile(template: Template, onClick: () -> Unit, modifier: Modifier = Modifier, aspect: Float = 3f / 4f) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clickable(onClickLabel = template.name, onClick = onClick)
            .border(LINE, Posely.colors.ink),
    ) {
        val image = rememberPoseImage(template.imageUrl, maxWidthPx = 520)
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = template.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(aspect),
            )
        } else {
            ImagePlaceholder(Modifier.fillMaxWidth().aspectRatio(aspect))
        }
    }
}

private val LINE = 0.75.dp

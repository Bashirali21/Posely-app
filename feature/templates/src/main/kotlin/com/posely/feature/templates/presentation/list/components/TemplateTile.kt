package com.posely.feature.templates.presentation.list.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.posely.data.templates.domain.model.Template
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.image.ImagePlaceholder
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.theme.Posely

/** A template preview on a sticker card with its name underneath. [aspect] (width over height) gives the grid its varied heights. */
@Composable
internal fun TemplateTile(template: Template, onClick: () -> Unit, modifier: Modifier = Modifier, aspect: Float = 3f / 4f) {
    Column(modifier = modifier) {
        StickerCard(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect),
            cornerRadius = 16.dp,
            shadowOffset = 3.dp,
            contentPadding = PaddingValues(0.dp),
            onClick = onClick,
            onClickLabel = template.name,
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
        Text(
            text = template.name,
            style = Posely.type.caption,
            color = Posely.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }
}

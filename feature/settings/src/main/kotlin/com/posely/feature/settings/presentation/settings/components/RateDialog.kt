package com.posely.feature.settings.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** "Enjoying Posely?" with five tappable stars; Rate stays disabled until a star is picked. */
@Composable
internal fun RateDialog(rating: Int, onStarClick: (Int) -> Unit, onSubmit: () -> Unit, onDismiss: () -> Unit) {
    val colors = Posely.colors
    Dialog(onDismissRequest = onDismiss) {
        StickerCard(color = colors.surface) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.rate_title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(R.string.rate_body), style = Posely.type.body, color = colors.inkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { onStarClick(star) }) {
                            Icon(
                                imageVector = if (star <= rating) PoselyIcons.StarFilled else PoselyIcons.Star,
                                contentDescription = stringResource(R.string.rate_star, star),
                                tint = if (star <= rating) colors.yellow else colors.ink,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StickerButton(
                        text = stringResource(R.string.rate_not_now),
                        onClick = onDismiss,
                        style = StickerButtonStyle.Surface,
                        modifier = Modifier.weight(1f),
                    )
                    StickerButton(
                        text = stringResource(R.string.rate_submit),
                        onClick = onSubmit,
                        enabled = rating > 0,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

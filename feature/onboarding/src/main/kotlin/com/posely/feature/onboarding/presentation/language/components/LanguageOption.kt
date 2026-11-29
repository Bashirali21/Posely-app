package com.posely.feature.onboarding.presentation.language.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.posely.data.settings.domain.model.AppLanguage
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** One language sticker; the selected one turns yellow with a check. */
@Composable
internal fun LanguageOption(
    language: AppLanguage,
    selected: Boolean,
    rotation: Float,
    onClick: () -> Unit,
) {
    val colors = Posely.colors
    StickerCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected },
        color = if (selected) colors.yellow else colors.surface,
        rotation = if (selected) rotation else 0f,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = language.nativeName,
                style = Posely.type.headline,
                color = if (selected) colors.onSticker else colors.ink,
            )
            if (selected) {
                Icon(PoselyIcons.Check, contentDescription = null, tint = colors.onSticker, modifier = Modifier.size(24.dp))
            }
        }
    }
}

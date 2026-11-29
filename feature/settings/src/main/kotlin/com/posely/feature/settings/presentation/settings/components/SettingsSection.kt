package com.posely.feature.settings.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely

/** A titled group of rows on one sticker card. */
@Composable
internal fun SettingsSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = Posely.type.label, color = Posely.colors.inkMuted, modifier = Modifier.padding(start = 6.dp))
        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            color = Posely.colors.surface,
            shadowOffset = 4.dp,
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            Column(content = content)
        }
    }
}

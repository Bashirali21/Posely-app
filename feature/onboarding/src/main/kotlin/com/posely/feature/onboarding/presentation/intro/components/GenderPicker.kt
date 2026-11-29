package com.posely.feature.onboarding.presentation.intro.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely

/** Three big sticker choices; the choice decides which pose variants show first. */
@Composable
internal fun GenderPicker(selected: GenderPreference, onSelect: (GenderPreference) -> Unit) {
    val colors = Posely.colors
    val options = listOf(
        Triple(GenderPreference.Women, R.string.gender_women, colors.pink),
        Triple(GenderPreference.Men, R.string.gender_men, colors.mint),
        Triple(GenderPreference.Everyone, R.string.gender_everyone, colors.yellow),
    )
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        options.forEachIndexed { i, (value, label, fill) ->
            val isSelected = value == selected
            StickerCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        this.selected = isSelected
                        role = Role.RadioButton
                    },
                color = if (isSelected) fill else colors.surface,
                rotation = if (isSelected) (if (i % 2 == 0) -1.5f else 1.5f) else 0f,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                onClick = { onSelect(value) },
            ) {
                Text(
                    text = stringResource(label),
                    style = Posely.type.title,
                    color = if (isSelected) colors.onSticker else colors.ink,
                )
            }
        }
    }
}

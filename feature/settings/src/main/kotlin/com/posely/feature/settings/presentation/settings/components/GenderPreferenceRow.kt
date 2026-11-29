package com.posely.feature.settings.presentation.settings.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.designsystem.R
import com.posely.designsystem.component.PillChip
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** "Show me poses for" with Women / Men / Everyone chips; the choice saves right away. */
@Composable
internal fun GenderPreferenceRow(selected: GenderPreference, onSelect: (GenderPreference) -> Unit, modifier: Modifier = Modifier) {
    val colors = Posely.colors
    Column(modifier = modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(PoselyIcons.User, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.settings_show_poses_for), style = Posely.type.body, color = colors.ink)
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GenderPreference.entries.forEach { preference ->
                PillChip(
                    text = stringResource(preference.label()),
                    selected = preference == selected,
                    onClick = { onSelect(preference) },
                )
            }
        }
    }
}

private fun GenderPreference.label(): Int = when (this) {
    GenderPreference.Women -> R.string.gender_women
    GenderPreference.Men -> R.string.gender_men
    GenderPreference.Everyone -> R.string.gender_everyone
}

package com.posely.feature.poses.presentation.list.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.PillChip
import com.posely.feature.poses.presentation.list.model.PoseFilter

@Composable
internal fun FilterRow(filters: List<PoseFilter>, selected: PoseFilter, onSelect: (PoseFilter) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filters.forEach { filter ->
            PillChip(
                text = stringResource(
                    when (filter) {
                        PoseFilter.All -> R.string.poses_filter_all
                        PoseFilter.Solo -> R.string.poses_filter_solo
                        PoseFilter.Couple -> R.string.poses_filter_couple
                        PoseFilter.Group -> R.string.poses_filter_group
                    },
                ),
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

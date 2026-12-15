package com.posely.feature.home.presentation.home.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.PillChip
import com.posely.feature.home.presentation.home.model.FeedFilter

/** "For you / Women / Men / No face" chips above the feed. */
@Composable
internal fun FeedFilterRow(
    selected: FeedFilter,
    onSelect: (FeedFilter) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FeedFilter.entries.forEach { filter ->
            PillChip(
                text = stringResource(filter.label()),
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

private fun FeedFilter.label(): Int = when (this) {
    FeedFilter.ForYou -> R.string.home_filter_for_you
    FeedFilter.Women -> R.string.gender_women
    FeedFilter.Men -> R.string.gender_men
    FeedFilter.NoFace -> R.string.home_filter_no_face
}

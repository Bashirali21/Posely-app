package com.posely.feature.templates.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.data.templates.domain.model.Template
import com.posely.data.templates.domain.model.TemplateCategory
import com.posely.designsystem.R
import com.posely.designsystem.component.PillChip
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.templates.presentation.list.components.TemplateTile

/** Varied tile shapes (width over height) so the grid feels like a feed, not a table. Repeats every three. */
private val ASPECTS = floatArrayOf(0.72f, 0.86f, 0.62f)

@Composable
fun TemplatesScreen(state: TemplatesUiState, onAction: (TemplatesUiAction) -> Unit) {
    val colors = Posely.colors
    val gridState = rememberLazyStaggeredGridState()
    // A new list (the full catalog arriving after the bundled one, or another category) starts at the top,
    // instead of keeping the old first item's place and landing mid-list.
    LaunchedEffect(state.selectedCategoryId, state.visibleTemplates.firstOrNull()?.id) { gridState.scrollToItem(0) }
    Column(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        // The title and the chips stay put; only the grid scrolls.
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.templates_title), style = Posely.type.title, color = colors.ink)
            Text(stringResource(R.string.templates_subtitle), style = Posely.type.caption, color = colors.inkMuted)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                PillChip(
                    text = stringResource(R.string.templates_for_you),
                    selected = state.selectedCategoryId == null,
                    onClick = { onAction(TemplatesUiAction.OnCategoryClick(null)) },
                )
            }
            items(state.categories, key = { it.id }) { category ->
                PillChip(
                    text = category.title,
                    selected = state.selectedCategoryId == category.id,
                    onClick = { onAction(TemplatesUiAction.OnCategoryClick(category.id)) },
                )
            }
        }
        LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 100.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalItemSpacing = 14.dp,
        ) {
            if (!state.aiReady) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    StickerCard(modifier = Modifier.fillMaxWidth(), color = colors.yellow) {
                        Text(stringResource(R.string.templates_coming_soon), style = Posely.type.label, color = colors.onSticker)
                    }
                }
            }
            itemsIndexed(state.visibleTemplates, key = { _, t -> t.id }) { index, template ->
                TemplateTile(
                    template = template,
                    onClick = { onAction(TemplatesUiAction.OnTemplateClick(template.id)) },
                    aspect = ASPECTS[index % ASPECTS.size],
                )
            }
        }
    }
}

@Preview
@Composable
private fun TemplatesScreenPreview() {
    val list = listOf(Template("a", "time_travel", "80s studio", "m", ""), Template("b", "time_travel", "70s disco", "m", ""), Template("c", "cinematic", "Noir", "m", ""))
    PoselyTheme {
        TemplatesScreen(
            state = TemplatesUiState(categories = listOf(TemplateCategory("time_travel", "Time Travel", list)), forYou = list),
            onAction = {},
        )
    }
}

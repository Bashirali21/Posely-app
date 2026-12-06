package com.posely.feature.templates.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import com.posely.designsystem.image.ImagePlaceholder
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.posely.data.templates.domain.model.Template
import com.posely.data.templates.domain.model.TemplateCategory
import com.posely.designsystem.R
import com.posely.designsystem.component.PillChip
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.templates.presentation.list.components.TemplateTile


@Composable
fun TemplatesScreen(state: TemplatesUiState, onAction: (TemplatesUiAction) -> Unit) {
    val colors = Posely.colors
    val density = LocalDensity.current
    val gridState = rememberLazyStaggeredGridState()
    // The header (title and chips) slides up and out of the way while the user scrolls down and comes back as soon as
    // they scroll up. [headerOffsetPx] runs from 0 (shown) to -headerHeightPx (hidden).
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var headerOffsetPx by rememberSaveable { mutableFloatStateOf(0f) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                headerOffsetPx = (headerOffsetPx + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                return Offset.Zero
            }
        }
    }
    // A new list (the full catalog arriving after the bundled one, or another category) starts at the top. Coming back
    // to the same list (back from a template) must NOT: the scroll position the user left is kept.
    val listKey = "${state.selectedCategoryId}/${state.visibleTemplates.firstOrNull()?.id}"
    var shownKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(listKey) {
        if (shownKey != null && shownKey != listKey) {
            gridState.scrollToItem(0)
            headerOffsetPx = 0f
        }
        shownKey = listKey
    }
    // clipToBounds: the header slides up out of this box, and must not draw over the status bar above it.
    Box(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().clipToBounds().nestedScroll(connection)) {
        // A staggered contact sheet: two flush columns, no gaps, only thin ink lines between pictures of varied
        // heights. The same grid is used for For you and for every category.
        LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            // The first row starts below the header, with a gap so the chips never touch the pictures.
            contentPadding = PaddingValues(top = with(density) { headerHeightPx.toDp() } + HEADER_GAP, bottom = 100.dp),
        ) {
            if (!state.aiReady) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    StickerCard(modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp), color = colors.yellow) {
                        Text(stringResource(R.string.templates_coming_soon), style = Posely.type.label, color = colors.onSticker)
                    }
                }
            }
            if (state.visibleTemplates.isEmpty()) {
                // Nothing yet (the catalog is still being read): pulsing blank tiles in the same staggered shape.
                items(LOADING_TILES, key = { "loading_$it" }) { index ->
                    Box(Modifier.fillMaxWidth().aspectRatio(tileAspect("loading_$index")).border(0.75.dp, colors.ink)) {
                        ImagePlaceholder(Modifier.fillMaxSize())
                    }
                }
            }
            items(state.visibleTemplates, key = { it.id }) { template ->
                TemplateTile(
                    template = template,
                    onClick = { onAction(TemplatesUiAction.OnTemplateClick(template.id)) },
                    aspect = tileAspect(template.id),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .offset { IntOffset(0, headerOffsetPx.roundToInt()) }
                .background(colors.background),
        ) {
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
        }
    }
}

private val HEADER_GAP = 14.dp

/**
 * Width over height for a tile. Taken from the template's id, so a picture keeps its shape wherever it appears,
 * and the mix of tall, regular and short tiles looks the same on every visit.
 */
internal fun tileAspect(id: String): Float = ASPECTS[(id.hashCode() and 0x7FFFFFFF) % ASPECTS.size]

private val ASPECTS = floatArrayOf(0.62f, 0.75f, 0.9f, 0.68f, 0.82f)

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

private const val LOADING_TILES = 8

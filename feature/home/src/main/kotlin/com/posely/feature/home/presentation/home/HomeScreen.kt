package com.posely.feature.home.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.error.appErrorMessage
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.home.presentation.home.components.CategoryBubble
import com.posely.feature.home.presentation.home.components.FeedFilterRow
import com.posely.feature.home.presentation.home.components.FeedPoseCard
import com.posely.feature.home.presentation.home.components.HomeLoading
import com.posely.feature.home.presentation.home.components.HomeTopBar
import com.posely.feature.home.presentation.home.components.TemplatePromoCard
import com.posely.feature.home.presentation.home.model.CategoryUiModel
import com.posely.feature.home.presentation.home.model.FeedPoseUiModel

/** Home: category bubbles, feed filters and a Pinterest-style feed of pose photos. */
@Composable
fun HomeScreen(state: HomeUiState, onAction: (HomeUiAction) -> Unit) {
    val colors = Posely.colors
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val dir = LocalLayoutDirection.current
    val headerPadding = 18.dp
    val poseMargin = 14.dp
    val promoMargin = 18.dp
    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        when {
            state.isLoading && state.categories.isEmpty() -> HomeLoading()
            state.error != null && state.categories.isEmpty() -> Column(
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(appErrorMessage(state.error.type), style = Posely.type.headline, color = colors.ink)
                StickerButton(
                    text = stringResource(R.string.action_retry),
                    onClick = { onAction(HomeUiAction.OnRetryClick) },
                )
            }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                // Pinned: the top bar, the categories and the For you filters. Only the feed below scrolls.
                Column(
                    modifier = Modifier.padding(
                        start = insets.calculateStartPadding(dir),
                        end = insets.calculateEndPadding(dir),
                        top = insets.calculateTopPadding() + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = headerPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HomeTopBar(
                            isPremium = state.isPremium,
                            onSettingsClick = { onAction(HomeUiAction.OnSettingsClick) },
                            onMyPhotosClick = { onAction(HomeUiAction.OnMyPhotosClick) },
                            onSavedClick = { onAction(HomeUiAction.OnSavedClick) },
                            onProClick = { onAction(HomeUiAction.OnProClick) },
                        )
                        if (!state.isOnline) {
                            StickerTag(text = stringResource(R.string.offline_banner), color = colors.surface, rotation = -1f)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = headerPadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.categories, key = { it.id }) { category ->
                            CategoryBubble(
                                category = category,
                                onClick = { onAction(HomeUiAction.OnCategoryClick(category.id)) },
                            )
                        }
                    }
                    FeedFilterRow(
                        selected = state.filter,
                        contentPadding = PaddingValues(horizontal = headerPadding),
                        onSelect = { onAction(HomeUiAction.OnFilterClick(it)) },
                    )
                }
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = insets.calculateStartPadding(dir) + poseMargin,
                        end = insets.calculateEndPadding(dir) + poseMargin,
                        top = 12.dp,
                        bottom = insets.calculateBottomPadding() + 100.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 12.dp,
                ) {
                    // First thing in the feed: what Templates is. It goes away once the user has opened Templates.
                    if (state.showTemplatePromo) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "template_promo") {
                            TemplatePromoCard(
                                modifier = Modifier.padding(horizontal = promoMargin - poseMargin),
                                onTryClick = { onAction(HomeUiAction.OnTemplatePromoClick) },
                            )
                        }
                    }
                    items(state.feed, key = { it.key }) { pose ->
                        FeedPoseCard(
                            pose = pose,
                            onClick = { onAction(HomeUiAction.OnPoseClick(pose.poseId, pose.variantKey)) },
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    PoselyTheme {
        HomeScreen(
            state = HomeUiState(
                isLoading = false,
                categories = listOf(
                    CategoryUiModel("mirror_selfie", "Mirror Selfie", "#FF9EC7", 4, inSeason = false, coverImagePath = null),
                    CategoryUiModel("cafe", "Café", "#FF8A5B", 4, inSeason = false, coverImagePath = null),
                ),
                feed = listOf(
                    FeedPoseUiModel("mirror_face_cover", "women", "Face Cover", "Mirror Selfie", "", 1.5f, isLocked = false),
                    FeedPoseUiModel("cafe_chin_rest", "men", "Chin Rest", "Café", "", 1.28f, isLocked = true),
                ),
            ),
            onAction = {},
        )
    }
}

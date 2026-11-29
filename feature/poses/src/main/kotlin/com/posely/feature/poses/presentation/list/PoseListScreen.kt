package com.posely.feature.poses.presentation.list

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.error.appErrorMessage
import com.posely.designsystem.motion.rememberStickerEntrance
import com.posely.designsystem.motion.stickerEntrance
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.poses.presentation.list.components.FilterRow
import com.posely.feature.poses.presentation.list.components.PoseCard
import com.posely.feature.poses.presentation.list.components.PoseListHeader

@Composable
fun PoseListScreen(
    state: PoseListUiState,
    snackbar: SnackbarHostState,
    onAction: (PoseListUiAction) -> Unit,
) {
    val colors = Posely.colors
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val dir = LocalLayoutDirection.current
    val title = if (state.isSavedList) stringResource(R.string.poses_saved_title) else state.title

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = insets.calculateStartPadding(dir) + 22.dp,
                end = insets.calculateEndPadding(dir) + 22.dp,
                top = insets.calculateTopPadding() + 12.dp,
                bottom = insets.calculateBottomPadding() + 28.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PoseListHeader(
                    title = title,
                    colorHex = state.colorHex,
                    onBackClick = { onAction(PoseListUiAction.OnBackClick) },
                )
            }
            if (state.availableFilters.size > 1) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FilterRow(
                        filters = state.availableFilters,
                        selected = state.filter,
                        onSelect = { onAction(PoseListUiAction.OnFilterClick(it)) },
                    )
                }
            }
            when {
                state.isLoading && state.cards.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.ink)
                    }
                }
                state.error != null && state.cards.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(appErrorMessage(state.error.type), style = Posely.type.headline, color = colors.ink)
                        StickerButton(
                            text = stringResource(R.string.action_retry),
                            onClick = { onAction(PoseListUiAction.OnRetryClick) },
                        )
                    }
                }
                state.cards.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(if (state.isSavedList) R.string.poses_saved_empty else R.string.poses_empty),
                        style = Posely.type.body,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(vertical = 40.dp),
                    )
                }
                else -> itemsIndexed(state.cards, key = { _, c -> c.poseId }) { index, card ->
                    val entrance = rememberStickerEntrance(index)
                    PoseCard(
                        modifier = Modifier.stickerEntrance { entrance.value },
                        card = card,
                        rotation = if (index % 2 == 0) -1.5f else 1.5f,
                        onClick = { onAction(PoseListUiAction.OnPoseClick(card.poseId)) },
                        onSaveClick = { onAction(PoseListUiAction.OnSaveClick(card.poseId)) },
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = insets.calculateBottomPadding()))
    }
}

@Preview
@Composable
private fun PoseListScreenPreview() {
    PoselyTheme {
        PoseListScreen(
            state = PoseListUiState(title = "Mirror Selfie", isLoading = false),
            snackbar = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}

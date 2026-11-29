package com.posely.feature.photos.presentation.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.photos.presentation.gallery.components.EmptyPhotos
import com.posely.feature.photos.presentation.gallery.components.GalleryTopBar
import com.posely.feature.photos.presentation.gallery.components.PhotoTile

@Composable
fun GalleryScreen(state: GalleryUiState, snackbar: SnackbarHostState, onAction: (GalleryUiAction) -> Unit) {
    val colors = Posely.colors
    Box(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            GalleryTopBar(
                onBackClick = { onAction(GalleryUiAction.OnBackClick) },
                modifier = Modifier.padding(vertical = 12.dp),
            )
            when {
                state.isLoading -> Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = colors.ink, modifier = Modifier.align(Alignment.Center))
                }
                state.photos.isEmpty() -> Box(Modifier.fillMaxSize()) {
                    EmptyPhotos(modifier = Modifier.align(Alignment.Center).padding(32.dp))
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.photos, key = { it }) { uri ->
                        PhotoTile(uri = uri, onClick = { onAction(GalleryUiAction.OnPhotoClick(uri)) })
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Preview
@Composable
private fun GalleryScreenEmptyPreview() {
    PoselyTheme {
        GalleryScreen(state = GalleryUiState(isLoading = false), snackbar = SnackbarHostState(), onAction = {})
    }
}

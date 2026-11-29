package com.posely.app.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely

/** The three main areas of the app, shown as bottom tabs. */
internal enum class MainTab { Poses, Templates, MyPhotos }

/**
 * Content with the bottom tab bar over it. The bar slides away when the user scrolls down and
 * comes back as soon as they scroll up, so it never covers the photos they are browsing.
 */
@Composable
internal fun MainShell(selected: MainTab, onSelect: (MainTab) -> Unit, content: @Composable () -> Unit) {
    var barVisible by remember { mutableStateOf(true) }
    val scrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -SCROLL_THRESHOLD) barVisible = false else if (available.y > SCROLL_THRESHOLD) barVisible = true
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(selected) { barVisible = true }
    Box(modifier = Modifier.fillMaxSize().background(Posely.colors.background).nestedScroll(scrollWatcher)) {
        content()
        AnimatedVisibility(
            visible = barVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            MainBottomBar(selected = selected, onSelect = onSelect)
        }
    }
}

private const val SCROLL_THRESHOLD = 6f

@Composable
private fun MainBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = Posely.colors
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        HorizontalDivider(thickness = 2.5.dp, color = colors.outline)
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            BarItem(PoselyIcons.Camera, stringResource(R.string.nav_poses), selected == MainTab.Poses) { onSelect(MainTab.Poses) }
            BarItem(PoselyIcons.Star, stringResource(R.string.nav_templates), selected == MainTab.Templates) { onSelect(MainTab.Templates) }
            BarItem(PoselyIcons.Gallery, stringResource(R.string.nav_my_photos), selected == MainTab.MyPhotos) { onSelect(MainTab.MyPhotos) }
        }
    }
}

@Composable
private fun BarItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Posely.colors
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) colors.lilac else colors.surface)
                .then(if (selected) Modifier.border(BorderStroke(2.dp, colors.outline), CircleShape) else Modifier)
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
        }
        Text(label, style = Posely.type.caption, color = colors.ink)
    }
}

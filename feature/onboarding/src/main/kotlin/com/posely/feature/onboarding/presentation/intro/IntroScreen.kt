package com.posely.feature.onboarding.presentation.intro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.onboarding.presentation.intro.components.GenderPicker
import com.posely.feature.onboarding.presentation.intro.components.IntroIllustration
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val PAGE_COUNT = 3

@Composable
fun IntroScreen(
    state: IntroUiState,
    snackbar: SnackbarHostState,
    onAction: (IntroUiAction) -> Unit,
) {
    val colors = Posely.colors
    val pager = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isLast = pager.currentPage == PAGE_COUNT - 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (!isLast) {
                    TextButton(onClick = { scope.launch { pager.animateScrollToPage(PAGE_COUNT - 1) } }) {
                        Text(stringResource(R.string.action_skip), style = Posely.type.label, color = colors.ink)
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                // Swiping tilts and shrinks the outgoing page a little, like flipping stickers.
                val pageOffset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                val tiltModifier = Modifier.graphicsLayer {
                    rotationZ = pageOffset * 8f
                    val s = 1f - 0.08f * abs(pageOffset).coerceAtMost(1f)
                    scaleX = s
                    scaleY = s
                }
                when (page) {
                    0 -> IntroPage(
                        modifier = tiltModifier,
                        title = stringResource(R.string.onboarding_1_title),
                        body = stringResource(R.string.onboarding_1_body),
                    ) { IntroIllustration(variant = 0) }
                    1 -> IntroPage(
                        modifier = tiltModifier,
                        title = stringResource(R.string.onboarding_2_title),
                        body = stringResource(R.string.onboarding_2_body),
                    ) { IntroIllustration(variant = 1) }
                    else -> IntroPage(
                        modifier = tiltModifier,
                        title = stringResource(R.string.onboarding_3_title),
                        body = stringResource(R.string.onboarding_3_body),
                    ) {
                        GenderPicker(
                            selected = state.gender,
                            onSelect = { onAction(IntroUiAction.OnGenderClick(it)) },
                        )
                    }
                }
            }
            PageDots(current = pager.currentPage)
            StickerButton(
                text = stringResource(if (isLast) R.string.action_get_started else R.string.action_continue),
                onClick = {
                    if (isLast) {
                        onAction(IntroUiAction.OnGetStartedClick)
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                loading = state.isFinishing,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun IntroPage(title: String, body: String, modifier: Modifier = Modifier, art: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { art() }
        Text(title, style = Posely.type.display, color = Posely.colors.ink)
        Text(body, style = Posely.type.body, color = Posely.colors.inkMuted)
    }
}

@Composable
private fun PageDots(current: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        repeat(PAGE_COUNT) { i ->
            Box(
                modifier = Modifier
                    .size(height = 10.dp, width = if (i == current) 26.dp else 10.dp)
                    .clip(CircleShape)
                    .background(if (i == current) Posely.colors.ink else Posely.colors.lilac),
            )
        }
    }
}

@Preview
@Composable
private fun IntroScreenPreview() {
    PoselyTheme { IntroScreen(state = IntroUiState(), snackbar = remember { SnackbarHostState() }, onAction = {}) }
}

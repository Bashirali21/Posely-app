package com.posely.feature.onboarding.presentation.language

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.onboarding.presentation.language.components.LanguageOption

@Composable
fun LanguageScreen(state: LanguageUiState, onAction: (LanguageUiAction) -> Unit) {
    val colors = Posely.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
        if (state.fromSettings) {
            StickerIconButton(
                icon = PoselyIcons.Back,
                contentDescription = stringResource(R.string.action_back),
                onClick = { onAction(LanguageUiAction.OnBackClick) },
            )
            Spacer(Modifier.height(16.dp))
        } else {
            Icon(PoselyIcons.Globe, contentDescription = null, tint = colors.ink, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(16.dp))
        }
        Text(stringResource(R.string.language_title), style = Posely.type.display, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.language_subtitle), style = Posely.type.body, color = colors.inkMuted)
        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            state.languages.forEachIndexed { index, language ->
                LanguageOption(
                    language = language,
                    selected = language == state.selected,
                    rotation = if (index % 2 == 0) -1f else 1f,
                    onClick = { onAction(LanguageUiAction.OnLanguageClick(language)) },
                )
            }
        }
        StickerButton(
            text = stringResource(R.string.action_continue),
            onClick = { onAction(LanguageUiAction.OnContinueClick) },
            enabled = state.selected != null,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Preview
@Composable
private fun LanguageScreenPreview() {
    PoselyTheme { LanguageScreen(state = LanguageUiState(), onAction = {}) }
}

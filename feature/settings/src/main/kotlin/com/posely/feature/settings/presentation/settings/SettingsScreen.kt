package com.posely.feature.settings.presentation.settings

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.settings.presentation.settings.components.GenderPreferenceRow
import com.posely.feature.settings.presentation.settings.components.RateDialog
import com.posely.feature.settings.presentation.settings.components.SettingsRow
import com.posely.feature.settings.presentation.settings.components.SettingsSection
import java.util.Locale

@Composable
fun SettingsScreen(state: SettingsUiState, snackbar: SnackbarHostState, onAction: (SettingsUiAction) -> Unit) {
    val colors = Posely.colors
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }
    }
    // While the app follows the phone's language, show that language's own name.
    val languageName = state.languageName ?: Locale.getDefault().let { it.getDisplayLanguage(it).replaceFirstChar(Char::uppercase) }
    Box(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StickerIconButton(
                    icon = PoselyIcons.Back,
                    size = 32.dp,
                    iconSize = 16.dp,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = { onAction(SettingsUiAction.OnBackClick) },
                )
                Text(stringResource(R.string.settings_title), style = Posely.type.title, color = colors.ink)
            }
            SettingsSection(title = stringResource(R.string.settings_general)) {
                SettingsRow(
                    icon = PoselyIcons.Globe,
                    label = stringResource(R.string.settings_language),
                    value = languageName,
                    onClick = { onAction(SettingsUiAction.OnLanguageClick) },
                )
                RowDivider()
                GenderPreferenceRow(
                    selected = state.genderPreference,
                    onSelect = { onAction(SettingsUiAction.OnGenderClick(it)) },
                )
                RowDivider()
                SettingsRow(
                    icon = PoselyIcons.Gallery,
                    label = stringResource(R.string.settings_my_photos),
                    onClick = { onAction(SettingsUiAction.OnMyPhotosClick) },
                )
            }
            SettingsSection(title = stringResource(R.string.settings_about)) {
                SettingsRow(PoselyIcons.Star, stringResource(R.string.settings_rate), { onAction(SettingsUiAction.OnRateClick) })
                RowDivider()
                SettingsRow(PoselyIcons.Share, stringResource(R.string.settings_share), { onAction(SettingsUiAction.OnShareClick) })
                RowDivider()
                SettingsRow(PoselyIcons.Shield, stringResource(R.string.settings_privacy), { onAction(SettingsUiAction.OnPrivacyClick) })
                RowDivider()
                SettingsRow(PoselyIcons.Mail, stringResource(R.string.settings_contact), { onAction(SettingsUiAction.OnContactClick) })
            }
            if (version.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.settings_version, version),
                    style = Posely.type.caption,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                )
            }
        }
        if (state.showRateDialog) {
            RateDialog(
                rating = state.rating,
                onStarClick = { onAction(SettingsUiAction.OnRateStarClick(it)) },
                onSubmit = { onAction(SettingsUiAction.OnRateSubmit) },
                onDismiss = { onAction(SettingsUiAction.OnRateDismiss) },
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = Posely.colors.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = 16.dp))
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    PoselyTheme {
        SettingsScreen(state = SettingsUiState(languageName = "English"), snackbar = SnackbarHostState(), onAction = {})
    }
}

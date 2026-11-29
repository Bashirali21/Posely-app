package com.posely.feature.settings.presentation.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.R
import com.posely.designsystem.error.HandleAppErrors

/** Settings wrapper: in-app moves become callbacks, outside links become system intents. */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenLanguage: () -> Unit,
    onOpenMyPhotos: () -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.settings_share)
    val shareText = stringResource(R.string.settings_share_text, storeWebLink(context))
    val feedbackSubject = stringResource(R.string.settings_feedback_subject)
    HandleAppErrors(viewModel.errors, snackbar)
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            SettingsUiEffect.Close -> onClose()
            SettingsUiEffect.OpenLanguage -> onOpenLanguage()
            SettingsUiEffect.OpenMyPhotos -> onOpenMyPhotos()
            SettingsUiEffect.OpenStoreListing -> {
                val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
                if (!context.tryStart(market)) context.tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(storeWebLink(context))))
            }
            SettingsUiEffect.SendFeedback -> context.tryStart(
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${SettingsLinks.SUPPORT_EMAIL}"))
                    .putExtra(Intent.EXTRA_SUBJECT, feedbackSubject),
            )
            SettingsUiEffect.ShareApp -> context.tryStart(
                Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText), shareTitle),
            )
            SettingsUiEffect.OpenPrivacyPolicy ->
                context.tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(SettingsLinks.PRIVACY_POLICY_URL)))
        }
    }
    SettingsScreen(state = state, snackbar = snackbar, onAction = viewModel::onAction)
}

private fun storeWebLink(context: Context) = "https://play.google.com/store/apps/details?id=${context.packageName}"

/** Starts an outside app; false when the phone has nothing that can handle it (e.g. no email app). */
private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

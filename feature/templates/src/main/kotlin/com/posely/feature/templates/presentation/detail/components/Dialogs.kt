package com.posely.feature.templates.presentation.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.annotation.StringRes
import com.posely.data.templates.domain.model.ReportReason
import com.posely.feature.templates.presentation.detail.FailureKind
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely

/** Shown once, before the first upload: the photo goes to an AI service and is deleted afterwards. */
@Composable
internal fun ConsentDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    val colors = Posely.colors
    Dialog(onDismissRequest = onDismiss) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.template_consent_title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(R.string.template_consent_body), style = Posely.type.body, color = colors.inkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StickerButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        style = StickerButtonStyle.Surface,
                        modifier = Modifier.weight(1f),
                    )
                    StickerButton(
                        text = stringResource(R.string.template_consent_accept),
                        onClick = onAccept,
                        style = StickerButtonStyle.Yellow,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Report a result without leaving the app (a Google Play requirement for AI-generated content). */
@Composable
internal fun ReportDialog(onReason: (ReportReason) -> Unit, onDismiss: () -> Unit) {
    val colors = Posely.colors
    Dialog(onDismissRequest = onDismiss) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.template_report_title), style = Posely.type.headline, color = colors.ink)
                ReportOption(R.string.template_report_sexual) { onReason(ReportReason.Sexual) }
                ReportOption(R.string.template_report_hateful) { onReason(ReportReason.Hateful) }
                ReportOption(R.string.template_report_misleading) { onReason(ReportReason.Misleading) }
                ReportOption(R.string.template_report_other) { onReason(ReportReason.Other) }
                StickerButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    style = StickerButtonStyle.Surface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ReportOption(label: Int, onClick: () -> Unit) {
    StickerButton(
        text = stringResource(label),
        onClick = onClick,
        style = StickerButtonStyle.Pink,
        modifier = Modifier.fillMaxWidth(),
        height = 46.dp,
    )
}

/** One-time download of the on-device safety check. Cancel stops it; nothing is sent while it runs. */
@Composable
internal fun SafetyDownloadDialog(percent: Int?, onCancel: () -> Unit) {
    val colors = Posely.colors
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.template_safety_title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(R.string.template_safety_body), style = Posely.type.body, color = colors.inkMuted)
                if (percent == null) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.ink, trackColor = colors.background)
                } else {
                    LinearProgressIndicator(
                        progress = { percent / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.ink,
                        trackColor = colors.background,
                    )
                    Text("$percent%", style = Posely.type.label, color = colors.ink)
                }
                StickerButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onCancel,
                    style = StickerButtonStyle.Surface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Explains why a photo, result or edit was refused. A blocked photo is cleared so a different one can be picked. */
@Composable
internal fun BlockedDialog(kind: FailureKind, onDismiss: () -> Unit) {
    val colors = Posely.colors
    @StringRes val title = when (kind) {
        FailureKind.BlockedInput -> R.string.template_blocked_input_title
        FailureKind.BlockedOutput -> R.string.template_blocked_output_title
        else -> R.string.template_blocked_text_title
    }
    @StringRes val body = when (kind) {
        FailureKind.BlockedInput -> R.string.template_blocked_input_body
        FailureKind.BlockedOutput -> R.string.template_blocked_output_body
        else -> R.string.template_blocked_text_body
    }
    @StringRes val button = if (kind == FailureKind.BlockedInput) R.string.template_blocked_choose_another else R.string.template_blocked_ok
    Dialog(onDismissRequest = onDismiss) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(body), style = Posely.type.body, color = colors.inkMuted)
                StickerButton(
                    text = stringResource(button),
                    onClick = onDismiss,
                    style = StickerButtonStyle.Yellow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** "Leave and lose this?" shown on back while a photo is being made or has not been saved. */
@Composable
internal fun DiscardDialog(@StringRes title: Int, @StringRes body: Int, @StringRes leave: Int, onStay: () -> Unit, onLeave: () -> Unit) {
    val colors = Posely.colors
    Dialog(onDismissRequest = onStay) {
        StickerCard(color = colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(title), style = Posely.type.headline, color = colors.ink)
                Text(stringResource(body), style = Posely.type.body, color = colors.inkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StickerButton(
                        text = stringResource(leave),
                        onClick = onLeave,
                        style = StickerButtonStyle.Surface,
                        modifier = Modifier.weight(1f),
                    )
                    StickerButton(
                        text = stringResource(R.string.template_discard_stay),
                        onClick = onStay,
                        style = StickerButtonStyle.Yellow,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

package com.posely.feature.templates.presentation.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.posely.data.templates.domain.model.ReportReason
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

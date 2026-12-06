package com.posely.feature.templates.presentation.detail

import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.posely.data.templates.domain.model.Template
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerButtonStyle
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.image.ImagePlaceholder
import com.posely.designsystem.image.PhotoImage
import com.posely.designsystem.image.rememberPoseImage
import com.posely.designsystem.theme.Posely
import com.posely.feature.templates.presentation.detail.components.BlockedDialog
import com.posely.feature.templates.presentation.detail.components.ConsentDialog
import com.posely.feature.templates.presentation.detail.components.ReportDialog
import com.posely.feature.templates.presentation.detail.components.SafetyDownloadDialog

@Composable
fun TemplateDetailScreen(state: TemplateDetailUiState, snackbar: SnackbarHostState, onAction: (TemplateDetailUiAction) -> Unit) {
    val colors = Posely.colors
    Box(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StickerIconButton(PoselyIcons.Back, stringResource(R.string.action_back), onClick = { onAction(TemplateDetailUiAction.OnBackClick) })
                Text(state.template?.name.orEmpty(), style = Posely.type.title, color = colors.ink)
            }
            if (state.phase == DetailPhase.Done && (state.result != null || state.reported)) {
                ResultSection(state, onAction)
            } else {
                PickSection(state, onAction)
            }
            state.failure?.takeUnless { it.isBlock() }?.let { FailureCard(it) }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
        if (state.phase == DetailPhase.Generating && !state.downloadingSafety) GeneratingOverlay()
        state.failure?.takeIf { it.isBlock() }?.let { kind ->
            BlockedDialog(kind = kind, onDismiss = { onAction(TemplateDetailUiAction.OnBlockedDismiss) })
        }
        if (state.downloadingSafety) {
            SafetyDownloadDialog(percent = state.safetyPercent, onCancel = { onAction(TemplateDetailUiAction.OnSafetyCancel) })
        }
        if (state.showConsent) {
            ConsentDialog(onAccept = { onAction(TemplateDetailUiAction.OnConsentAccept) }, onDismiss = { onAction(TemplateDetailUiAction.OnConsentDismiss) })
        }
        if (state.showReport) {
            ReportDialog(onReason = { onAction(TemplateDetailUiAction.OnReportReason(it)) }, onDismiss = { onAction(TemplateDetailUiAction.OnReportDismiss) })
        }
    }
}

@Composable
private fun ColumnScope.PickSection(state: TemplateDetailUiState, onAction: (TemplateDetailUiAction) -> Unit) {
    val colors = Posely.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.template_detail_template), style = Posely.type.caption, color = colors.inkMuted)
            state.template?.let { TemplateImage(it) }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.template_detail_your_photo), style = Posely.type.caption, color = colors.inkMuted)
            StickerCard(
                modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
                color = colors.surface,
                contentPadding = PaddingValues(0.dp),
                onClick = { onAction(TemplateDetailUiAction.OnAddPhotoClick) },
                onClickLabel = stringResource(if (state.photoUri == null) R.string.template_add_photo else R.string.template_change_photo),
            ) {
                if (state.photoUri != null) {
                    PhotoImage(source = state.photoUri, contentDescription = null, modifier = Modifier.fillMaxSize(), maxSidePx = 900)
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.template_add_photo), style = Posely.type.label, color = colors.ink)
                        Text(stringResource(R.string.template_add_photo_hint), style = Posely.type.caption, color = colors.inkMuted, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.template_sample_photos_title), style = Posely.type.caption, color = colors.inkMuted)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            val sampleUris = listOf(
                "asset:///sample_photos/sample_1.jpg",
                "asset:///sample_photos/sample_2.jpg",
                "asset:///sample_photos/sample_3.jpg",
                "asset:///sample_photos/sample_4.jpg",
            )
            sampleUris.forEach { sampleUri ->
                val isSelected = state.photoUri == sampleUri
                StickerCard(
                    modifier = Modifier.width(72.dp).aspectRatio(3f / 4f),
                    color = if (isSelected) colors.pink else colors.surface,
                    contentPadding = PaddingValues(0.dp),
                    onClick = { onAction(TemplateDetailUiAction.OnPhotoPicked(sampleUri)) },
                ) {
                    PhotoImage(
                        source = sampleUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        maxSidePx = 300,
                    )
                }
            }
        }
    }
    // The text box exists only for templates that print the user's own text (a birth year, a name).
    state.template?.textInput?.let { input ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(input.label, style = Posely.type.caption, color = colors.ink)
            OutlinedTextField(
                value = state.tweak,
                onValueChange = { onAction(TemplateDetailUiAction.OnTweakChange(it)) },
                placeholder = { Text(input.hint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (input.kind == "year") KeyboardType.Number else KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    StickerButton(
        text = stringResource(R.string.template_create),
        onClick = { onAction(TemplateDetailUiAction.OnCreateClick) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
    state.triesLeft?.takeIf { state.showTries }?.let {
        Text(stringResource(R.string.template_tries_left, it), style = Posely.type.caption, color = colors.inkMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun ColumnScope.ResultSection(state: TemplateDetailUiState, onAction: (TemplateDetailUiAction) -> Unit) {
    val colors = Posely.colors
    val bytes = state.result
    if (bytes != null) {
        val bitmap = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
        StickerCard(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f), contentPadding = PaddingValues(0.dp)) {
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = state.template?.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                ImagePlaceholder(Modifier.fillMaxSize())
            }
            StickerTag(
                text = stringResource(R.string.template_ai_label),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StickerButton(
                text = stringResource(if (state.savedUri == null) R.string.template_save else R.string.template_saved),
                onClick = { onAction(TemplateDetailUiAction.OnSaveClick) },
                enabled = state.savedUri == null,
                loading = state.isSaving,
                leadingIcon = PoselyIcons.Check,
                modifier = Modifier.weight(1f),
            )
            StickerButton(
                text = stringResource(R.string.template_share),
                onClick = { onAction(TemplateDetailUiAction.OnShareClick) },
                style = StickerButtonStyle.Pink,
                leadingIcon = PoselyIcons.Share,
                modifier = Modifier.weight(1f),
            )
        }
        TextButton(onClick = { onAction(TemplateDetailUiAction.OnReportClick) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.template_report), style = Posely.type.label, color = colors.inkMuted)
        }
    } else {
        Text(stringResource(R.string.template_report_thanks), style = Posely.type.headline, color = colors.ink)
    }
    StickerButton(
        text = stringResource(R.string.template_try_another),
        onClick = { onAction(TemplateDetailUiAction.OnTryAnotherClick) },
        style = StickerButtonStyle.Surface,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
    state.triesLeft?.takeIf { state.showTries }?.let {
        Text(stringResource(R.string.template_tries_left, it), style = Posely.type.caption, color = colors.inkMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun TemplateImage(template: Template) {
    StickerCard(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f), contentPadding = PaddingValues(0.dp)) {
        val image = rememberPoseImage(template.imageUrl, maxWidthPx = 700)
        if (image != null) {
            Image(bitmap = image, contentDescription = template.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            ImagePlaceholder(Modifier.fillMaxSize())
        }
    }
}

private fun FailureKind.isBlock() = this == FailureKind.BlockedInput || this == FailureKind.BlockedOutput || this == FailureKind.BlockedText

@Composable
private fun FailureCard(kind: FailureKind) {
    @StringRes val message = when (kind) {
        FailureKind.BlockedInput -> R.string.template_failure_blocked_input
        FailureKind.BlockedOutput -> R.string.template_failure_blocked_output
        FailureKind.BlockedText -> R.string.template_failure_blocked_text
        FailureKind.NoTriesLeft -> R.string.template_failure_no_tries
        FailureKind.SlowDown -> R.string.template_failure_slow_down
        FailureKind.Unavailable -> R.string.template_failure_unavailable
        FailureKind.NotConfigured -> R.string.template_failure_not_configured
        FailureKind.BadPhoto -> R.string.template_failure_bad_photo
        FailureKind.SafetyUnavailable -> R.string.template_failure_safety
        FailureKind.TextNeeded -> R.string.template_failure_text_needed
    }
    StickerCard(modifier = Modifier.fillMaxWidth(), color = Posely.colors.pink) {
        Text(stringResource(message), style = Posely.type.label, color = Posely.colors.onSticker)
    }
}

@Composable
private fun GeneratingOverlay() {
    val colors = Posely.colors
    Box(modifier = Modifier.fillMaxSize().background(colors.background.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CircularProgressIndicator(color = colors.ink)
            Text(stringResource(R.string.template_generating), style = Posely.type.headline, color = colors.ink)
            Text(stringResource(R.string.template_generating_hint), style = Posely.type.caption, color = colors.inkMuted)
        }
    }
}

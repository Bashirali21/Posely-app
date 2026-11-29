package com.posely.feature.templates.presentation.detail

import androidx.compose.runtime.rememberUpdatedState
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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

@Composable
fun TemplateDetailRoute(viewModel: TemplateDetailViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.template_share)
    HandleAppErrors(viewModel.errors, snackbar)
    // The system photo picker needs no gallery permission: the user hands over one photo.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onAction(TemplateDetailUiAction.OnPhotoPicked(uri.toString()))
    }
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            TemplateDetailUiEffect.Close -> onClose()
            TemplateDetailUiEffect.PickPhoto ->
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            is TemplateDetailUiEffect.SharePhoto -> {
                val send = Intent(Intent.ACTION_SEND)
                    .setType("image/jpeg")
                    .putExtra(Intent.EXTRA_STREAM, Uri.parse(effect.uri))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, shareTitle))
            }
        }
    }
    val trySave = rememberSaveGate { viewModel.onAction(TemplateDetailUiAction.OnSaveClick) }
    TemplateDetailScreen(
        state = state,
        snackbar = snackbar,
        onAction = { if (it == TemplateDetailUiAction.OnSaveClick) trySave() else viewModel.onAction(it) },
    )
}

/** Android 8 and 9 need the storage permission to write into the gallery; newer versions need nothing. */
@Composable
private fun rememberSaveGate(onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val latest = rememberUpdatedState(onGranted)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) latest.value()
    }
    return {
        val needs = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needs) launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else latest.value()
    }
}

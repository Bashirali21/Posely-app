package com.posely.feature.camera.presentation.preview

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posely.core.mvi.CollectEffect
import com.posely.designsystem.error.HandleAppErrors
import com.google.android.play.core.review.ReviewManagerFactory

/** Photo review after the shutter. System back means "retake", so nothing is kept by accident. */
@Composable
fun PreviewRoute(viewModel: PreviewViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    HandleAppErrors(viewModel.errors, snackbar)
    BackHandler { viewModel.onAction(PreviewUiAction.OnRetakeClick) }
    val activity = LocalActivity.current
    CollectEffect(viewModel.effect) { effect ->
        when (effect) {
            PreviewUiEffect.Close -> onClose()
            PreviewUiEffect.RequestReview -> activity?.let { launchInAppReview(it) }
        }
    }
    val trySave = rememberSaveGate { viewModel.onAction(PreviewUiAction.OnSaveClick) }
    PreviewScreen(
        state = state,
        snackbar = snackbar,
        onAction = { if (it == PreviewUiAction.OnSaveClick) trySave() else viewModel.onAction(it) },
    )
}

/** Shows Google Play's review sheet over the app. Failures are silent: the review is optional. */
private fun launchInAppReview(activity: Activity) {
    val manager = ReviewManagerFactory.create(activity)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        if (request.isSuccessful) manager.launchReviewFlow(activity, request.result)
    }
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

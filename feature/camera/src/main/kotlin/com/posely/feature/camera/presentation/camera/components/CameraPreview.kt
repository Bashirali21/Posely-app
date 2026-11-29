package com.posely.feature.camera.presentation.camera.components

import android.content.Context
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import java.io.File
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Which lenses this phone has, reported once the camera service answers. */
internal data class AvailableCameras(val front: Boolean, val back: Boolean)

/**
 * CameraX preview bound to this navigation entry's lifecycle. The hardware is
 * UI-owned, so binding lives here, not in the ViewModel.
 *
 * Edge cases handled: phones with only one lens ([onCamerasKnown]), and a
 * camera that cannot start because another app holds it or the device
 * policy blocks it ([onCameraError]).
 */
@Composable
internal fun CameraPreview(
    frontCamera: Boolean,
    onCaptureReady: (ImageCapture) -> Unit,
    onCamerasKnown: (AvailableCameras) -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCaptureReady by rememberUpdatedState(onCaptureReady)
    val currentOnCamerasKnown by rememberUpdatedState(onCamerasKnown)
    val currentOnCameraError by rememberUpdatedState(onCameraError)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(frontCamera, lifecycleOwner) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(context)
        provider = cameraProvider
        // A leaf platform boundary: CameraX reports a busy or missing camera by throwing.
        try {
            val cameras = AvailableCameras(
                front = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA),
                back = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA),
            )
            currentOnCamerasKnown(cameras)
            val useFront = if (frontCamera) cameras.front else !cameras.back
            val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            currentOnCaptureReady(capture)
        } catch (_: IllegalArgumentException) {
            currentOnCameraError()
        } catch (_: IllegalStateException) {
            currentOnCameraError()
        } catch (_: CameraInfoUnavailableException) {
            currentOnCameraError()
        }
    }
    DisposableEffect(Unit) {
        onDispose { provider?.unbindAll() }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}

/** Saves a JPEG to Pictures/Posely through MediaStore (no storage permission on Android 10+). */
internal fun takePhoto(
    context: Context,
    capture: ImageCapture,
    path: String,
    frontCamera: Boolean,
    onSaved: () -> Unit,
    onFailed: () -> Unit,
) {
    // Into a private file first: the photo only reaches the gallery if the user saves it on the preview.
    val metadata = ImageCapture.Metadata().apply { isReversedHorizontal = frontCamera }
    val options = ImageCapture.OutputFileOptions.Builder(File(path)).setMetadata(metadata).build()
    capture.takePicture(
        options,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) = onSaved()
            override fun onError(exception: ImageCaptureException) = onFailed()
        },
    )
}

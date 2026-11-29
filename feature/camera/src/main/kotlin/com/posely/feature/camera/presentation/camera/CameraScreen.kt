package com.posely.feature.camera.presentation.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.image.PoseImage
import com.posely.designsystem.theme.Posely
import com.posely.feature.camera.presentation.camera.components.AvailableCameras
import com.posely.feature.camera.presentation.camera.components.CameraPreview
import com.posely.feature.camera.presentation.camera.components.GuideOverlay
import com.posely.feature.camera.presentation.camera.components.GuideControls
import com.posely.feature.camera.presentation.camera.components.GuideScaleRange
import com.posely.feature.camera.presentation.camera.components.PermissionPrompt
import com.posely.feature.camera.presentation.camera.components.ShutterBar
import com.posely.feature.camera.presentation.camera.components.takePhoto
import kotlinx.coroutines.launch

@Composable
fun CameraScreen(state: CameraUiState, snackbar: SnackbarHostState, onAction: (CameraUiAction) -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colors = Posely.colors

    fun cameraGranted() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    // Ephemeral visuals and hardware state: owned here, never mirrored into UiState.
    var hasPermission by remember { mutableStateOf(cameraGranted()) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var frontCamera by rememberSaveable { mutableStateOf(false) }
    var cameras by remember { mutableStateOf(AvailableCameras(front = true, back = true)) }
    var cameraError by remember { mutableStateOf(false) }
    var mirroredByUser by rememberSaveable { mutableStateOf(false) }
    var strength by rememberSaveable { mutableFloatStateOf(0.85f) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showExample by rememberSaveable { mutableStateOf(true) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    val drawOn = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }

    // Returning from system Settings: pick up a permission granted there.
    LifecycleResumeEffect(Unit) {
        hasPermission = cameraGranted()
        if (hasPermission) permanentlyDenied = false
        onPauseOrDispose { }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        // Denied without a rationale means "don't ask again": only Settings can help now.
        permanentlyDenied = !granted &&
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == false
    }
    // The signature moment: the guide sketches itself onto the live camera.
    LaunchedEffect(state.guide, hasPermission) {
        if (state.guide != null && hasPermission) {
            drawOn.snapTo(0f)
            drawOn.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
        }
    }
    // The front preview is mirrored, so the guide follows unless the user flips it back.
    val mirrored = frontCamera != mirroredByUser

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .safeDrawingPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF3A3546)),
            ) {
                when {
                    !hasPermission -> PermissionPrompt(
                        permanentlyDenied = permanentlyDenied,
                        onAllowClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenSettingsClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                            )
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                    cameraError -> Text(
                        text = stringResource(R.string.camera_unavailable),
                        style = Posely.type.body,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    )
                    else -> {
                        CameraPreview(
                            frontCamera = frontCamera,
                            onCaptureReady = { capture = it },
                            onCamerasKnown = { cameras = it },
                            onCameraError = { cameraError = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                        state.guide?.let { guide ->
                            GuideOverlay(
                                guide = guide,
                                strength = strength,
                                mirrored = mirrored,
                                scale = scale,
                                offset = offset,
                                drawProgress = drawOn.value,
                                onTransform = { zoom, pan ->
                                    scale = (scale * zoom).coerceIn(GuideScaleRange)
                                    offset += pan
                                },
                            )
                        }
                    }
                }

                when {
                    state.isLoading -> CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
                    state.guideMissing && hasPermission -> StickerTag(
                        text = stringResource(R.string.camera_outline_missing),
                        color = colors.surface,
                        rotation = 0f,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    )
                    state.guide != null && hasPermission && !cameraError -> Text(
                        text = stringResource(R.string.camera_gesture_hint),
                        style = Posely.type.caption,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                    )
                }

                // Shutter flash: brief white veil, the universal "photo taken" signal.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = flash.value }
                        .background(Color.White),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StickerIconButton(
                        icon = PoselyIcons.Back,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = { onAction(CameraUiAction.OnBackClick) },
                    )
                    if (state.poseName.isNotEmpty()) {
                        StickerTag(text = state.poseName, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                    StickerIconButton(
                        icon = PoselyIcons.Eye,
                        contentDescription = stringResource(R.string.camera_show_example),
                        onClick = { showExample = !showExample },
                    )
                }

                if (showExample && state.examplePhotoPath != null) {
                    ExampleSticker(
                        path = state.examplePhotoPath,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 76.dp),
                    )
                }
            }

            if (state.guide != null && hasPermission) {
                GuideControls(
                    strength = strength,
                    onStrengthChange = { strength = it },
                    scale = scale,
                    onScaleChange = { scale = it },
                )
            }
            ShutterBar(
                enabled = hasPermission && capture != null && !cameraError,
                canSwitch = cameras.front && cameras.back,
                onMirrorClick = { mirroredByUser = !mirroredByUser },
                onShutterClick = {
                    val c = capture ?: return@ShutterBar
                    val path = state.nextCapturePath ?: return@ShutterBar
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    scope.launch {
                        flash.snapTo(0.85f)
                        flash.animateTo(0f, tween(durationMillis = 260))
                    }
                    takePhoto(
                        context = context,
                        capture = c,
                        path = path,
                        frontCamera = frontCamera,
                        onSaved = { onAction(CameraUiAction.OnPhotoCaptured(path)) },
                        onFailed = { onAction(CameraUiAction.OnPhotoFailed) },
                    )
                },
                onSwitchClick = {
                    capture = null
                    cameraError = false
                    frontCamera = !frontCamera
                },
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp))
    }
}

/** Small tilted photo of the example pose; it hides itself until the photo exists. */
@Composable
private fun ExampleSticker(path: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    PoseImage(
        path = path,
        contentDescription = stringResource(R.string.camera_example_photo),
        modifier = modifier
            .width(64.dp)
            .height(96.dp)
            .graphicsLayer { rotationZ = -4f }
            .clip(shape)
            .border(2.5.dp, Color.White, shape),
    )
}

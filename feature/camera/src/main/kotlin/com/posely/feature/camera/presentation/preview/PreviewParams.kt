package com.posely.feature.camera.presentation.preview

/** What the preview screen is opened with: the capture file and the pose it was taken with. */
data class PreviewParams(val photoPath: String, val poseId: String)

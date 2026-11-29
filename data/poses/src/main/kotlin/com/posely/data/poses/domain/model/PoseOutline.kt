package com.posely.data.poses.domain.model

/** A normalised point on the source photo (0..1 of width and height). */
data class OutlinePoint(val x: Float, val y: Float)

/**
 * Traced guide for one pose variant. Paths are SVG path data in normalised
 * coordinates; [aspect] is the source photo's width / height.
 * [anchors] maps body parts (head, rightHand, hips…) to points for hints.
 */
data class PoseOutline(
    val aspect: Float,
    val paths: List<String>,
    val inner: List<String>,
    val anchors: Map<String, OutlinePoint>,
)

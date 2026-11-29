package com.posely.data.poses.domain.model

/** Who is in the pose. */
enum class PoseType { Solo, Couple, Group }

/** A handwritten hint and the body part it sits next to (head, rightHand, legs…). */
data class PoseHint(val text: String, val anchor: String)

/**
 * One generated look of a pose, e.g. the women or men version.
 * [key] is the variant id from the catalog (women, men, couple, group_f…).
 * [imagePath] and [outlinePath] are asset paths (offline bundle) or URLs (remote catalog).
 * [hasPhoto] is false while the bundled example photo has not been generated yet.
 * [ghostPath] is the see-through cut-out of the person shown in the camera.
 */
data class PoseVariant(
    val key: String,
    val imagePath: String,
    val outlinePath: String,
    val hasPhoto: Boolean = true,
    val ghostPath: String? = null,
)

/** A pose in the library. */
data class Pose(
    val id: String,
    val categoryId: String,
    val name: String,
    val type: PoseType,
    val fullBody: Boolean,
    val tags: List<String>,
    val hints: List<PoseHint>,
    val steps: List<String>,
    val variants: List<PoseVariant>,
) {
    /** First variant matching [preferredKeys] in order, else the first variant. */
    fun preferredVariant(preferredKeys: List<String>): PoseVariant =
        preferredKeys.firstNotNullOfOrNull { key -> variants.firstOrNull { it.key == key } } ?: variants.first()

    /** The variant with [key], or the first one if it no longer exists. */
    fun variantOrFirst(key: String?): PoseVariant = variants.firstOrNull { it.key == key } ?: variants.first()
}

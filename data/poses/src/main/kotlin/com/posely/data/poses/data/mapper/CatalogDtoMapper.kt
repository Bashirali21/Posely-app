package com.posely.data.poses.data.mapper

import com.posely.data.poses.data.local.dto.CatalogDto
import com.posely.data.poses.data.local.dto.CategoryDto
import com.posely.data.poses.data.local.dto.OutlineDto
import com.posely.data.poses.data.local.dto.PoseDto
import com.posely.data.poses.data.local.dto.SeasonDto
import com.posely.data.poses.domain.model.OutlinePoint
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.poses.domain.model.PoseCategory
import com.posely.data.poses.domain.model.PoseHint
import com.posely.data.poses.domain.model.PoseOutline
import com.posely.data.poses.domain.model.PoseType
import com.posely.data.poses.domain.model.PoseVariant
import com.posely.data.poses.domain.model.Season
import java.time.MonthDay
import java.time.format.DateTimeFormatter

private val MonthDayFormat = DateTimeFormatter.ofPattern("MM-dd")

/**
 * [photoFiles] are the file names present in assets/poses/images, used to mark bundled
 * variants that have a photo; remote variants carry their own URLs in `media`.
 */
internal fun CatalogDto.toDomain(photoFiles: Set<String>, isRemote: Boolean): PoseCatalog {
    val knownCategories = categories.map { it.id }.toSet()
    return PoseCatalog(
        categories = categories.map { it.toDomain() },
        // Poses pointing at a missing category are dropped instead of crashing the list.
        poses = poses.filter { it.category in knownCategories && it.genders.isNotEmpty() }.map { it.toDomain(photoFiles) },
        isRemote = isRemote,
    )
}

internal fun CategoryDto.toDomain() = PoseCategory(
    id = id,
    name = name,
    colorHex = color,
    season = season?.toDomain(),
)

internal fun SeasonDto.toDomain(): Season? {
    val s = runCatching { MonthDay.parse(start, MonthDayFormat) }.getOrNull() ?: return null
    val e = runCatching { MonthDay.parse(end, MonthDayFormat) }.getOrNull() ?: return null
    return Season(s, e)
}

internal fun PoseDto.toDomain(photoFiles: Set<String>) = Pose(
    id = id,
    categoryId = category,
    name = name,
    type = when (type) {
        "couple" -> PoseType.Couple
        "group" -> PoseType.Group
        else -> PoseType.Solo
    },
    fullBody = framing != "half",
    tags = tags,
    hints = hints.map { PoseHint(it.text, it.anchor) },
    steps = steps,
    // File names match the generation jobs: <poseId>__<variant>.
    variants = genders.map { key ->
        val remote = media[key]
        if (remote != null) {
            PoseVariant(key = key, imagePath = remote.image, outlinePath = remote.outline, hasPhoto = true, ghostPath = remote.ghost)
        } else {
            // Bundled pose: files in the app's assets, named after the generation job.
            PoseVariant(
                key = key,
                imagePath = "poses/images/${id}__$key.webp",
                outlinePath = "poses/outlines/${id}__$key.json",
                hasPhoto = "${id}__$key.webp" in photoFiles,
                ghostPath = "poses/ghosts/${id}__$key.webp",
            )
        }
    },
)

internal fun OutlineDto.toDomain() = PoseOutline(
    aspect = aspect,
    paths = paths,
    inner = inner,
    anchors = anchors.mapNotNull { (k, v) -> if (v.size >= 2) k to OutlinePoint(v[0], v[1]) else null }.toMap(),
)

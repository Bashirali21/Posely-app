package com.posely.feature.poses.presentation.list.mapper

import com.posely.data.monetization.domain.model.AccessState
import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.poses.domain.model.PoseOutline
import com.posely.data.poses.domain.model.PoseType
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.designsystem.sketch.SketchPathData
import com.posely.feature.poses.presentation.list.model.PoseCardUiModel
import com.posely.feature.poses.presentation.list.model.PoseFilter

internal fun GenderPreference.variantKeys(): List<String> = when (this) {
    GenderPreference.Women -> listOf("women", "group_f", "couple", "group_mix")
    GenderPreference.Men -> listOf("men", "group_m", "couple", "group_mix")
    GenderPreference.Everyone -> listOf("women", "men", "couple", "group_mix", "group_f", "group_m")
}

internal fun Pose.isVisibleFor(preference: GenderPreference): Boolean =
    preference == GenderPreference.Everyone || variants.any { it.key in preference.variantKeys() }

internal fun PoseCatalog.indexInCategory(pose: Pose): Int = posesIn(pose.categoryId).indexOfFirst { it.id == pose.id }

internal fun PoseFilter.matches(type: PoseType): Boolean = when (this) {
    PoseFilter.All -> true
    PoseFilter.Solo -> type == PoseType.Solo
    PoseFilter.Couple -> type == PoseType.Couple
    PoseFilter.Group -> type == PoseType.Group
}

/** Only offer filters that would show something. */
internal fun List<PoseCardUiModel>.availableFilters(): List<PoseFilter> {
    val types = map { it.type }.toSet()
    val extra = listOf(PoseFilter.Solo, PoseFilter.Couple, PoseFilter.Group).filter { f -> types.any { f.matches(it) } }
    return if (extra.size > 1) listOf(PoseFilter.All) + extra else listOf(PoseFilter.All)
}

internal fun Pose.toCardUiModel(
    catalog: PoseCatalog,
    access: AccessState,
    preference: GenderPreference,
    savedIds: Set<String>,
    outline: PoseOutline?,
    nowMillis: Long,
): PoseCardUiModel {
    val variant = preferredVariant(preference.variantKeys())
    val category = catalog.categories.firstOrNull { it.id == categoryId }
    return PoseCardUiModel(
        poseId = id,
        variantKey = variant.key,
        name = name,
        type = type,
        colorHex = category?.colorHex ?: "#8EE3C8",
        imagePath = variant.imagePath,
        outline = outline?.paths.orEmpty().map { SketchPathData.parse(it) },
        outlineAspect = outline?.aspect ?: (2f / 3f),
        isLocked = access.isLocked(id, catalog.indexInCategory(this), nowMillis),
        isSaved = id in savedIds,
    )
}

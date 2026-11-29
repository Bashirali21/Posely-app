package com.posely.data.poses.data.local.dto

import kotlinx.serialization.Serializable

/** Wire shape of assets/poses/poses.json. Unknown keys (prompts, generation jobs) are ignored. */
@Serializable
internal data class CatalogDto(
    val categories: List<CategoryDto>,
    val poses: List<PoseDto>,
)

@Serializable
internal data class CategoryDto(
    val id: String,
    val name: String,
    val color: String = "#FFD23F",
    val season: SeasonDto? = null,
)

/** Month-day strings, "MM-dd". */
@Serializable
internal data class SeasonDto(val start: String, val end: String)

@Serializable
internal data class PoseDto(
    val id: String,
    val category: String,
    val name: String,
    val genders: List<String>,
    val type: String = "solo",
    val framing: String = "full",
    val tags: List<String> = emptyList(),
    val hints: List<HintDto> = emptyList(),
    val steps: List<String> = emptyList(),
    /** Remote catalog only: download URLs per variant key ("women", "men", "couple"…). */
    val media: Map<String, MediaDto> = emptyMap(),
)

/** Where one variant's files live online. */
@Serializable
internal data class MediaDto(val image: String, val outline: String, val ghost: String)

@Serializable
internal data class HintDto(val text: String, val anchor: String)

/** Wire shape of one outline file written by the tracing pipeline. */
@Serializable
internal data class OutlineDto(
    val version: Int = 1,
    val aspect: Float,
    val paths: List<String>,
    val inner: List<String> = emptyList(),
    val anchors: Map<String, List<Float>> = emptyMap(),
)

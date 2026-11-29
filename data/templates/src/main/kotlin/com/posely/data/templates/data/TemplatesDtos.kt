package com.posely.data.templates.data

import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.ModelSpec
import com.posely.data.templates.domain.model.Template
import com.posely.data.templates.domain.model.TemplateCatalog
import com.posely.data.templates.domain.model.TemplateCategory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Wire shape of the "templates" Remote Config JSON (template in remote_config/templates.json). */
@Serializable
internal data class CatalogDto(
    @SerialName("scene_base_url") val sceneBaseUrl: String = "",
    val categories: List<CategoryDto> = emptyList(),
)

@Serializable
internal data class CategoryDto(
    val id: String,
    val title: String,
    val templates: List<TemplateDto> = emptyList(),
)

@Serializable
internal data class TemplateDto(
    val id: String,
    val name: String,
    val gender: String = "",
    /** Path under [CatalogDto.sceneBaseUrl], or a full https address, or a bundled asset path. */
    val scene: String,
    /** Full https address of the scene, for templates whose [scene] is a bundled asset path. */
    val url: String? = null,
)

/** The "ai" section inside the "app_plan" JSON. Every field has a safe default. */
@Serializable
internal data class AiPlanDto(val ai: AiDto = AiDto())

@Serializable
internal data class AiDto(
    val enabled: Boolean = true,
    @SerialName("runware_key") val runwareKey: String = "",
    val model: String = AiConfig.DEFAULT_MODEL,
    val fallback: List<String> = listOf("seedream-5.5", "nano-banana-2.1"),
    /** Extra or changed models, keyed by a name of your choice. */
    val models: Map<String, ModelDto> = emptyMap(),
    @SerialName("daily_free_tries") val dailyFreeTries: Int = 5,
    @SerialName("disabled_templates") val disabledTemplates: List<String> = emptyList(),
)

@Serializable
internal data class ModelDto(
    val air: String,
    val width: Int? = null,
    val height: Int? = null,
    val resolution: String? = null,
)

internal fun CatalogDto.toDomain(): TemplateCatalog = TemplateCatalog(
    categories = categories.map { c ->
        TemplateCategory(
            id = c.id,
            title = c.title,
            templates = c.templates.map { t ->
                Template(
                    id = t.id,
                    categoryId = c.id,
                    name = t.name,
                    gender = t.gender,
                    imageUrl = if (t.scene.startsWith("http")) t.scene else sceneBaseUrl + t.scene,
                    sceneUrl = t.url ?: if (t.scene.startsWith("http")) t.scene else sceneBaseUrl + t.scene,
                )
            },
        )
    }.filter { it.templates.isNotEmpty() },
)

internal fun AiDto.toDomain(): AiConfig = AiConfig(
    enabled = enabled,
    runwareKey = runwareKey.trim(),
    model = model.trim().ifEmpty { AiConfig.DEFAULT_MODEL },
    fallback = fallback.map { it.trim() }.filter { it.isNotEmpty() },
    models = AiConfig.BUILT_IN_MODELS + models.mapValues { (_, m) -> ModelSpec(m.air, m.width, m.height, m.resolution) },
    dailyFreeTries = dailyFreeTries.coerceAtLeast(0),
    disabledTemplates = disabledTemplates.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
)

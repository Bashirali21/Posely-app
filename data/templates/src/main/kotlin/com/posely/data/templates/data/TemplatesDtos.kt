package com.posely.data.templates.data

import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.ModelSpec
import com.posely.data.templates.domain.model.Template
import com.posely.data.templates.domain.model.TemplateCatalog
import com.posely.data.templates.domain.model.TextInput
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

/** Wire shape of the "for_you" Remote Config JSON (remote_config/for_you.json). */
@Serializable
internal data class ForYouDto(
    /** Rules per mode ("swap", "effect"), sent first with every For you template. */
    val rules: Map<String, String> = emptyMap(),
    val styles: Map<String, ForYouStyleDto> = emptyMap(),
    val items: List<ForYouItemDto> = emptyList(),
)

@Serializable
internal data class ForYouStyleDto(
    /** "swap" (new scene, the user's face placed in it) or "effect" (the user's own photo, effect on top). */
    val mode: String = "swap",
    /** Look family used to keep similar-looking styles apart in the feed. */
    val group: String = "",
    val guidance: String = "",
    @SerialName("text_input") val textInput: TextInputDto? = null,
)

@Serializable
internal data class ForYouItemDto(
    val id: String,
    val name: String = "",
    val gender: String = "",
    /** Full https address of the reference picture. */
    val scene: String = "",
    val style: String = "",
    /** The pose or angle of this version; appended to the guidance. */
    val variant: String = "",
    /** 1, 2, 3...: shown first, in exactly this order. Everything else follows in the spread order. */
    val pin: Int? = null,
)

@Serializable
internal data class TextInputDto(
    val kind: String = "name",
    val label: String = "",
    val hint: String = "",
    @SerialName("max_length") val maxLength: Int = 20,
)

/** The bundled "template_guidance.json": a written look for each older template that has none in Remote Config. */
@Serializable
internal data class LegacyGuidanceDto(
    val rules: Map<String, String> = emptyMap(),
    val templates: Map<String, LegacyEntryDto> = emptyMap(),
)

@Serializable
internal data class LegacyEntryDto(val mode: String = "swap", val guidance: String = "")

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

/**
 * Builds the For you templates from the "for_you" JSON: each item carries its own picture address, name and gender,
 * and takes its prompt guidance (and text box, if its style has one) from its style. Items without a picture or a
 * style with guidance are skipped. Nothing here depends on the "templates" parameter.
 */
internal fun TemplateCatalog.withForYou(forYou: ForYouDto): TemplateCatalog {
    val list = forYou.items.mapNotNull { item ->
        val style = forYou.styles[item.style] ?: return@mapNotNull null
        if (item.scene.isBlank() || style.guidance.isBlank()) return@mapNotNull null
        val guidance = buildString {
            forYou.rules[style.mode]?.takeIf { it.isNotBlank() }?.let { append(it.trim()).append(' ') }
            append(style.guidance.trim())
            if (item.variant.isNotBlank()) append(" Pose and framing for this version: ").append(item.variant.trim()).append('.')
        }
        Template(
            id = item.id,
            categoryId = "for_you",
            name = item.name.ifBlank { item.style },
            gender = item.gender,
            imageUrl = item.scene,
            sceneUrl = item.scene,
            guidance = guidance,
            styleId = item.style,
            mode = style.mode,
            groupId = style.group.ifBlank { null },
            pin = item.pin,
            textInput = style.textInput?.let { TextInput(it.kind, it.label, it.hint, it.maxLength.coerceIn(1, 40)) },
        )
    }
    return copy(forYou = list)
}

/**
 * Gives the older templates (no guidance of their own) a bundled written look, so only the user's photo needs to be
 * sent to the model. A template that already has guidance, or has no bundled look, is left untouched.
 */
internal fun TemplateCatalog.withLegacyGuidance(legacy: LegacyGuidanceDto): TemplateCatalog {
    if (legacy.templates.isEmpty()) return this
    return copy(
        categories = categories.map { c ->
            c.copy(templates = c.templates.map { t ->
                val entry = legacy.templates[t.id]
                if (t.guidance != null || entry == null || entry.guidance.isBlank()) return@map t
                val guidance = buildString {
                    legacy.rules[entry.mode]?.takeIf { it.isNotBlank() }?.let { append(it.trim()).append(' ') }
                    append(entry.guidance.trim())
                }
                t.copy(guidance = guidance, mode = entry.mode)
            })
        },
    )
}

package com.posely.data.templates.data

import android.content.Context
import com.google.firebase.Firebase
import com.posely.core.remoteconfig.RemoteConfigSync
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.remoteConfig
import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.TemplateCatalog
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * Template catalog from the Remote Config parameters "templates" and "for_you", and AI settings from the "ai" section
 * of "app_plan". One simple rule, one thing on screen at a time, driven only by the shared [RemoteConfigSync]:
 *
 * - fetch running -> the catalog is EMPTY: the screen shows its loading layout;
 * - fetch failed  -> the templates bundled in the app (assets/templates.json);
 * - fetch worked  -> the remote templates (a wrong value in the console falls back to the bundled ones).
 *
 * If a failed fetch later succeeds (the sync retries by itself), the remote templates replace the bundled ones.
 */
@Single(binds = [TemplateRepository::class])
internal class DefaultTemplateRepository(private val context: Context, private val sync: RemoteConfigSync) : TemplateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val bundled = loadBundled()
    private val legacy = loadLegacy()
    private val _catalog = MutableStateFlow(TemplateCatalog())
    private val _ai = MutableStateFlow(AiConfig())

    override val catalog: StateFlow<TemplateCatalog> = _catalog.asStateFlow()
    override val aiConfig: StateFlow<AiConfig> = _ai.asStateFlow()

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            scope.launch {
                sync.status.combine(sync.fetches) { status, _ -> status }.collect { status ->
                    when (status) {
                        RemoteConfigSync.Status.Fetching -> Unit // stays empty: loading layout
                        RemoteConfigSync.Status.Failed -> showBundled()
                        RemoteConfigSync.Status.Fetched -> showRemote()
                    }
                }
            }
        } else {
            showBundled()
        }
    }

    private fun showBundled() {
        _catalog.value = bundled.withLegacyGuidance(legacy)
    }

    private fun showRemote() {
        val remote = Firebase.remoteConfig
        val base = remote.getString(CATALOG_KEY).takeIf { it.isNotBlank() }
            ?.let { decode<CatalogDto>(it) }?.toDomain()?.takeIf { it.categories.isNotEmpty() } ?: bundled
        val forYou = remote.getString(FOR_YOU_KEY).takeIf { it.isNotBlank() }?.let { decode<ForYouDto>(it) } ?: ForYouDto()
        _catalog.value = base.withLegacyGuidance(legacy).withForYou(forYou)
        remote.getString(PLAN_KEY).takeIf { it.isNotBlank() }?.let { decode<AiPlanDto>(it) }?.let { _ai.value = it.ai.toDomain() }
    }

    private inline fun <reified T> decode(raw: String): T? = try {
        json.decodeFromString<T>(raw)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun loadLegacy(): LegacyGuidanceDto = try {
        context.assets.open(LEGACY).bufferedReader().use { json.decodeFromString<LegacyGuidanceDto>(it.readText()) }
    } catch (_: Exception) {
        LegacyGuidanceDto()
    }

    private fun loadBundled(): TemplateCatalog = try {
        val raw = context.assets.open(BUNDLED).bufferedReader().use { it.readText() }
        json.decodeFromString<CatalogDto>(raw).toDomain()
    } catch (_: Exception) {
        TemplateCatalog()
    }

    private companion object {
        const val CATALOG_KEY = "templates"
        const val PLAN_KEY = "app_plan"
        const val FOR_YOU_KEY = "for_you"
        const val BUNDLED = "templates.json"
        const val LEGACY = "template_guidance.json"
    }
}

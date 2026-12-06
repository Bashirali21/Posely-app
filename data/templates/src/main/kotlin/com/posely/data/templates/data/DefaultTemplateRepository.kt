package com.posely.data.templates.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.posely.data.templates.domain.model.AiConfig
import com.posely.data.templates.domain.model.TemplateCatalog
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * Template catalog from the Remote Config parameter "templates" and AI settings from the "ai"
 * section of "app_plan". The 50 launch templates ship inside the app (assets/templates.json), so
 * the Templates tab is never empty; a fresh fetch replaces them quietly. A bad console paste keeps
 * whatever was working. Without google-services.json the bundled values stay.
 */
@Single(binds = [TemplateRepository::class])
internal class DefaultTemplateRepository(private val context: Context) : TemplateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var base = loadBundled()
    private val legacy = loadLegacy()
    private var forYou = ForYouDto()
    private val _catalog = MutableStateFlow(base.withLegacyGuidance(legacy))
    private val _ai = MutableStateFlow(AiConfig())

    override val catalog: StateFlow<TemplateCatalog> = _catalog.asStateFlow()
    override val aiConfig: StateFlow<AiConfig> = _ai.asStateFlow()

    private val cacheFile = java.io.File(context.filesDir, "templates_rc_cache.json")

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            // What the last launch received shows at once; Firebase's own stored copy arrives slowly after a cold start.
            readCache()?.let { publish(it.catalog, it.plan, it.forYou) }
            scope.launch { fetch() }
        }
    }

    @kotlinx.serialization.Serializable
    private data class RcCache(val catalog: String = "", val plan: String = "", val forYou: String = "")

    private fun readCache(): RcCache? = try {
        cacheFile.takeIf { it.exists() }?.readText()?.let { json.decodeFromString<RcCache>(it) }
    } catch (_: Exception) {
        null
    }

    private fun saveCache(catalog: String, plan: String, forYou: String) {
        if (catalog.isBlank() && plan.isBlank() && forYou.isBlank()) return
        try {
            val temp = java.io.File(cacheFile.parentFile, cacheFile.name + ".tmp")
            temp.writeText(json.encodeToString(RcCache.serializer(), RcCache(catalog, plan, forYou)))
            temp.renameTo(cacheFile)
        } catch (_: Exception) {
            // Could not save: next launch simply waits for Firebase.
        }
    }

    private suspend fun fetch() {
        val remote = Firebase.remoteConfig
        publish(remote.getString(CATALOG_KEY), remote.getString(PLAN_KEY), remote.getString(FOR_YOU_KEY))
        try {
            remote.setConfigSettingsAsync(remoteConfigSettings { minimumFetchIntervalInSeconds = 3600 }).await()
            remote.fetchAndActivate().await()
            val catalogJson = remote.getString(CATALOG_KEY)
            val planJson = remote.getString(PLAN_KEY)
            val forYouJson = remote.getString(FOR_YOU_KEY)
            publish(catalogJson, planJson, forYouJson)
            saveCache(catalogJson, planJson, forYouJson)
        } catch (_: FirebaseRemoteConfigException) {
            // Offline or throttled: the last activated values stay.
        }
    }

    private fun publish(catalogJson: String, planJson: String, forYouJson: String) {
        if (catalogJson.isNotBlank()) {
            decode<CatalogDto>(catalogJson)?.toDomain()?.takeIf { it.categories.isNotEmpty() }?.let { base = it }
        }
        if (forYouJson.isNotBlank()) {
            decode<ForYouDto>(forYouJson)?.let { forYou = it }
        }
        _catalog.value = base.withLegacyGuidance(legacy).withForYou(forYou)
        if (planJson.isNotBlank()) {
            decode<AiPlanDto>(planJson)?.let { _ai.value = it.ai.toDomain() }
        }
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

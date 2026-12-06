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
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * Template catalog from the Remote Config parameter "templates" and AI settings from the "ai"
 * section of "app_plan". The launch templates ship inside the app (assets/templates.json) only as a last
 * resort: the catalog stays EMPTY (the screen shows its loading layout) until the remote catalog, or the copy
 * saved from an earlier launch, is available. Only when the first fetch has failed (no internet) are the
 * bundled templates shown, and a later successful fetch replaces them. A bad console paste keeps whatever was
 * working. Without google-services.json the bundled values show at once.
 */
@Single(binds = [TemplateRepository::class])
internal class DefaultTemplateRepository(private val context: Context, private val sync: RemoteConfigSync) : TemplateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var base = loadBundled()
    private val legacy = loadLegacy()
    private var forYou = ForYouDto()
    /** Empty until remote data (or its saved copy) arrives, or the first fetch has failed. */
    private val _catalog = MutableStateFlow(TemplateCatalog())
    private var settled = false
    private val _ai = MutableStateFlow(AiConfig())

    override val catalog: StateFlow<TemplateCatalog> = _catalog.asStateFlow()
    override val aiConfig: StateFlow<AiConfig> = _ai.asStateFlow()

    private val cacheFile = java.io.File(context.filesDir, "templates_rc_cache.json")

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            // What the last launch received shows at once; Firebase's own stored copy arrives slowly after a cold start.
            readCache()?.let { publish(it.catalog, it.plan, it.forYou) }
            // Again after every fetch the shared sync finishes: at launch, and when the network comes back after a failure.
            scope.launch { sync.fetches.collect { onSynced(it) } }
            // The first fetch failed and nothing remote is known yet: only now show the bundled templates.
            scope.launch { sync.status.collect { if (it == RemoteConfigSync.Status.Failed) showBundledIfNothingRemote() } }
        } else {
            showBundledIfNothingRemote()
        }
    }

    @Synchronized
    private fun showBundledIfNothingRemote() {
        if (settled) return
        settled = true
        _catalog.value = base.withLegacyGuidance(legacy).withForYou(forYou)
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

    /** [fetchCount] 0 = nothing fetched yet (show what Firebase stored); above 0 = a fresh fetch worked (also keep a copy). */
    private fun onSynced(fetchCount: Int) {
        val remote = Firebase.remoteConfig
        val catalogJson = remote.getString(CATALOG_KEY)
        val planJson = remote.getString(PLAN_KEY)
        val forYouJson = remote.getString(FOR_YOU_KEY)
        publish(catalogJson, planJson, forYouJson)
        if (fetchCount > 0) saveCache(catalogJson, planJson, forYouJson)
    }

    @Synchronized
    private fun publish(catalogJson: String, planJson: String, forYouJson: String) {
        var gotRemote = false
        if (catalogJson.isNotBlank()) {
            decode<CatalogDto>(catalogJson)?.toDomain()?.takeIf { it.categories.isNotEmpty() }?.let { base = it; gotRemote = true }
        }
        if (forYouJson.isNotBlank()) {
            decode<ForYouDto>(forYouJson)?.let { forYou = it; gotRemote = true }
        }
        if (gotRemote) settled = true
        if (settled) _catalog.value = base.withLegacyGuidance(legacy).withForYou(forYou)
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

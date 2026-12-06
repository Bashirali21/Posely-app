package com.posely.data.poses.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import org.koin.core.annotation.Single
import java.io.File
import java.io.IOException

/**
 * The full pose catalog JSON from the Remote Config parameter [KEY] (a JSON value
 * template in remote_config/poses.json, made by tools/pose_pipeline/export_remote.py).
 *
 * - The last good catalog is also saved in a file of our own and read at once on the next launch
 *   (even offline), because Firebase returns its stored copy slowly after a cold start.
 * - A fresh fetch runs at launch. If it fails (no internet), the source waits
 *   for a working connection and fetches again, once.
 * - [state] is [RemoteCatalogState.Loading] only on a first launch while that fetch
 *   runs; a failed or timed-out fetch gives [RemoteCatalogState.Unavailable], and the
 *   app shows its offline bundle until a later fetch succeeds.
 */
@Single
internal class RemoteCatalogSource(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshLock = Mutex()
    private val _state = MutableStateFlow<RemoteCatalogState>(RemoteCatalogState.Unavailable)
    val state: StateFlow<RemoteCatalogState> = _state.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    /** The last good catalog, saved by us: Firebase hands its own stored copy back slowly after a cold start. */
    private val cacheFile = File(context.filesDir, CACHE_FILE)

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            // A catalog saved by an earlier launch shows at once, so the loading screen only ever appears on the very
            // first launch. The fetch (at most once an hour, set below) then updates it quietly in the background.
            _state.value = readCache()?.let(RemoteCatalogState::Loaded) ?: RemoteCatalogState.Loading
            scope.launch {
                current()?.let { publish(it) }
                if (!refresh()) {
                    if (_state.value == RemoteCatalogState.Loading) _state.value = RemoteCatalogState.Unavailable
                    waitForInternetThenRefresh()
                }
            }
        }
    }

    /** True when a fetch reached Firebase (the value may still be unchanged). */
    private suspend fun refresh(): Boolean = refreshLock.withLock {
        try {
            val fetched = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                // Same interval as the monetization keys: new templates reach users within an hour.
                Firebase.remoteConfig.setConfigSettingsAsync(
                    remoteConfigSettings {
                        minimumFetchIntervalInSeconds = 3600
                        fetchTimeoutInSeconds = FETCH_TIMEOUT_MS / 1000
                    },
                ).await()
                Firebase.remoteConfig.fetchAndActivate().await()
            } != null
            if (fetched) {
                val json = current()
                if (json != null) publish(json) else if (_state.value !is RemoteCatalogState.Loaded) _state.value = RemoteCatalogState.Unavailable
            }
            fetched
        } catch (_: FirebaseRemoteConfigException) {
            false
        }
    }

    /** Shows [json] and keeps a copy on disk for the next launch. Nothing changes when it is the same as before. */
    private fun publish(json: String) {
        // A wrong value in Remote Config (another parameter's JSON pasted by mistake) must never replace a good catalog or be saved.
        if (!looksLikeCatalog(json)) {
            if (_state.value !is RemoteCatalogState.Loaded) _state.value = RemoteCatalogState.Unavailable
            return
        }
        if ((_state.value as? RemoteCatalogState.Loaded)?.json == json) return
        _state.value = RemoteCatalogState.Loaded(json)
        try {
            val temp = File(cacheFile.parentFile, "$CACHE_FILE.tmp")
            temp.writeText(json)
            temp.renameTo(cacheFile)
        } catch (_: IOException) {
            // No room to save: the app still works, it just waits for Firebase next time.
        }
    }

    /** True when [json] is an object with a non-empty "poses" array: the shape of remote_config/poses.json. */
    private fun looksLikeCatalog(json: String): Boolean = try {
        (Json.parseToJsonElement(json) as? JsonObject)?.get("poses")?.jsonArray?.isNotEmpty() == true
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun readCache(): String? = try {
        cacheFile.takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() && looksLikeCatalog(it) }
    } catch (_: IOException) {
        null
    }

    private fun current(): String? = Firebase.remoteConfig.getString(KEY).takeIf { it.isNotBlank() }

    private fun waitForInternetThenRefresh() {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (refresh()) {
                        networkCallback?.let { connectivity.unregisterNetworkCallback(it) }
                        networkCallback = null
                    }
                }
            }
        }
        networkCallback = callback
        connectivity.registerNetworkCallback(request, callback)
    }

    private companion object {
        /** Remote Config parameter holding the catalog JSON. */
        const val KEY = "poses"
        const val CACHE_FILE = "poses_catalog_cache.json"

        /** A slow first fetch gives up after this and the offline poses show instead. */
        const val FETCH_TIMEOUT_MS = 10_000L
    }
}

/** Where the remote pose catalog stands. */
internal sealed interface RemoteCatalogState {
    /** First launch, fetch still running: nothing to show yet. */
    data object Loading : RemoteCatalogState

    /** The catalog JSON from Remote Config. */
    data class Loaded(val json: String) : RemoteCatalogState

    /** No remote catalog (offline, timed out or not published): use the offline bundle. */
    data object Unavailable : RemoteCatalogState
}

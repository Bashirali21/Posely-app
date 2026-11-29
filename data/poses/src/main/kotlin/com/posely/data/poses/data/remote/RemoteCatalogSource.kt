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
import org.koin.core.annotation.Single

/**
 * The full pose catalog JSON from the Remote Config parameter [KEY] (a JSON value
 * template in remote_config/poses.json, made by tools/pose_pipeline/export_remote.py).
 *
 * - The last activated value is kept on the phone by Firebase, so a catalog
 *   downloaded once is available on the next launch even offline.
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

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            _state.value = RemoteCatalogState.Loading
            scope.launch {
                // A catalog from an earlier launch shows at once; the fetch then updates it quietly.
                current()?.let { _state.value = RemoteCatalogState.Loaded(it) }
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
            if (fetched) _state.value = current()?.let(RemoteCatalogState::Loaded) ?: RemoteCatalogState.Unavailable
            fetched
        } catch (_: FirebaseRemoteConfigException) {
            false
        }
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

package com.posely.data.poses.data.remote

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.remoteConfig
import com.posely.core.remoteconfig.RemoteConfigSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import org.koin.core.annotation.Single

/**
 * The pose catalog JSON from the Remote Config parameter [KEY] (remote_config/poses.json). One simple rule, one
 * thing on screen at a time, driven only by the shared [RemoteConfigSync]:
 *
 * - fetch running  -> [RemoteCatalogState.Loading]: the screens show their loading layout;
 * - fetch failed   -> [RemoteCatalogState.Unavailable]: the offline poses in the app;
 * - fetch worked   -> [RemoteCatalogState.Loaded]: the remote poses (a wrong value in the console counts as failed).
 *
 * If a failed fetch later succeeds (the sync retries by itself), the remote poses replace the offline ones.
 */
@Single
internal class RemoteCatalogSource(context: Context, sync: RemoteConfigSync) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<RemoteCatalogState>(
        if (FirebaseApp.getApps(context).isNotEmpty()) RemoteCatalogState.Loading else RemoteCatalogState.Unavailable,
    )
    val state: StateFlow<RemoteCatalogState> = _state.asStateFlow()

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            scope.launch {
                sync.status.combine(sync.fetches) { status, _ -> status }.collect { status ->
                    _state.value = when (status) {
                        RemoteConfigSync.Status.Fetching -> RemoteCatalogState.Loading
                        RemoteConfigSync.Status.Failed -> RemoteCatalogState.Unavailable
                        RemoteConfigSync.Status.Fetched -> {
                            val json = Firebase.remoteConfig.getString(KEY)
                            if (looksLikeCatalog(json)) RemoteCatalogState.Loaded(json) else RemoteCatalogState.Unavailable
                        }
                    }
                }
            }
        }
    }

    /** True when [json] is an object with a non-empty "poses" array: the shape of remote_config/poses.json. */
    private fun looksLikeCatalog(json: String): Boolean = try {
        (Json.parseToJsonElement(json) as? JsonObject)?.get("poses")?.jsonArray?.isNotEmpty() == true
    } catch (_: IllegalArgumentException) {
        false
    }

    private companion object {
        /** Remote Config parameter holding the catalog JSON. */
        const val KEY = "poses"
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

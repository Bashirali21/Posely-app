package com.posely.core.remoteconfig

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single

/**
 * The one place that fetches Remote Config (poses, templates, for_you, app_plan), so every part of the app reads the
 * same fresh values and nothing fetches on its own.
 *
 * - It starts at app launch; the splash screen waits for the first attempt to finish ([awaitFirstAttempt]).
 * - If that attempt fails (no internet, timeout, server error), it tries again: at once whenever a working connection
 *   appears, after 5, 10, 20 and up to 60 seconds, and whenever the app comes to the front ([retryIfNeverFetched]),
 *   until one fetch succeeds.
 * - Firebase itself only goes to the network once an hour ([MIN_INTERVAL_SECONDS]); in between a fetch is instant.
 */
@Single
class RemoteConfigSync(private val context: Context) {

    enum class Status { Fetching, Fetched, Failed }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val hasFirebase = FirebaseApp.getApps(context).isNotEmpty()
    private var callback: ConnectivityManager.NetworkCallback? = null

    private val _status = MutableStateFlow(if (hasFirebase) Status.Fetching else Status.Failed)

    /** Fetching until the first attempt ends; Fetched once any fetch worked; Failed while none has. */
    val status: StateFlow<Status> = _status.asStateFlow()

    private val _fetches = MutableStateFlow(0)

    /** Counts successful fetch-and-activate runs. Collectors re-read their values every time it changes (0 = nothing fetched yet). */
    val fetches: StateFlow<Int> = _fetches.asStateFlow()

    init {
        if (hasFirebase) {
            scope.launch {
                if (!fetchOnce()) {
                    waitForInternet()
                    retryWithBackoff()
                }
            }
        }
    }

    /** Called when the app comes to the front: if nothing was ever fetched this run, try again now. */
    fun retryIfNeverFetched() {
        if (hasFirebase && _status.value == Status.Failed) scope.launch { fetchOnce() }
    }

    private suspend fun retryWithBackoff() {
        var wait = FIRST_RETRY_MS
        while (_status.value != Status.Fetched) {
            delay(wait)
            if (fetchOnce()) break
            wait = (wait * 2).coerceAtMost(MAX_RETRY_MS)
        }
    }

    /** Waits for the first fetch attempt to end, but never longer than [timeoutMs] (a slow network must not trap the user on the splash). */
    suspend fun awaitFirstAttempt(timeoutMs: Long) {
        withTimeoutOrNull(timeoutMs) { status.first { it != Status.Fetching } }
    }

    private suspend fun fetchOnce(): Boolean = lock.withLock {
        val ok = try {
            withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                Firebase.remoteConfig.setConfigSettingsAsync(
                    remoteConfigSettings {
                        minimumFetchIntervalInSeconds = MIN_INTERVAL_SECONDS
                        fetchTimeoutInSeconds = FETCH_TIMEOUT_MS / 1000
                    },
                ).await()
                Firebase.remoteConfig.fetchAndActivate().await()
            } != null
        } catch (_: FirebaseRemoteConfigException) {
            false
        }
        if (ok) {
            _fetches.value += 1
            _status.value = Status.Fetched
        } else if (_status.value != Status.Fetched) {
            _status.value = Status.Failed
        }
        ok
    }

    /** Fetches again whenever a working connection appears, until one fetch succeeds. */
    private fun waitForInternet() {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (fetchOnce() || _status.value == Status.Fetched) {
                        callback?.let { connectivity.unregisterNetworkCallback(it) }
                        callback = null
                    }
                }
            }
        }
        callback = cb
        connectivity.registerNetworkCallback(request, cb)
    }

    private companion object {
        const val MIN_INTERVAL_SECONDS = 3600L
        const val FETCH_TIMEOUT_MS = 10_000L
        const val FIRST_RETRY_MS = 5_000L
        const val MAX_RETRY_MS = 60_000L
    }
}

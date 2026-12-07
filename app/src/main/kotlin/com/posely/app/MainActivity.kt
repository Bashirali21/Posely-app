package com.posely.app

import android.os.Bundle
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.posely.app.splash.AnimatedSplash
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.posely.app.navigation.PoselyNavHost
import com.posely.core.remoteconfig.RemoteConfigSync
import com.posely.data.monetization.data.AdsConsentGate
import com.posely.data.settings.domain.model.AppSettings
import com.posely.data.settings.domain.repository.SettingsRepository
import com.posely.designsystem.theme.PoselyTheme
import org.koin.android.ext.android.inject

/**
 * Single activity. AppCompat is required for per-app language on Android 10 to 12.
 * The splash stays up until settings decide the first screen.
 */
class MainActivity : AppCompatActivity() {

    private val settings: SettingsRepository by inject()
    private val consent: AdsConsentGate by inject()
    private val remoteConfig: RemoteConfigSync by inject()
    private var startResolved = false
    private var remoteSettled by mutableStateOf(false)

    override fun onStart() {
        super.onStart()
        // Back in front: if Remote Config never arrived, try again now.
        remoteConfig.retryIfNeverFetched()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Light bars with dark icons in every phone theme, to match the always-light UI.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // The splash also waits for the first Remote Config fetch (at most 8 seconds, so a slow network never traps the
        // user). If it fails, the app opens with what it has and fetches again by itself when the network comes back.
        lifecycleScope.launch {
            remoteConfig.awaitFirstAttempt(REMOTE_WAIT_MS)
            remoteSettled = true
        }
        splash.setKeepOnScreenCondition { !(startResolved && remoteSettled) }
        consent.gather(this)
        // Only a fresh launch plays the intro; rotation and language changes recreate silently.
        val coldStart = savedInstanceState == null

        setContent {
            PoselyTheme {
                val settingsFlow = remember { settings.getSettingsStream() }
                val current: AppSettings? by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
                var showIntro by rememberSaveable { mutableStateOf(coldStart) }
                Box(Modifier.fillMaxSize()) {
                    current?.let { s ->
                        SideEffect { startResolved = true }
                        PoselyNavHost(onboardingDone = s.onboardingDone)
                    }
                    // Only once the system splash is gone: otherwise the intro would play hidden behind it while Remote Config loads.
                    if (showIntro && current != null && remoteSettled) {
                        AnimatedSplash(onFinished = { showIntro = false })
                    }
                }
            }
        }
    }

    private companion object {
        const val REMOTE_WAIT_MS = 8_000L
    }
}

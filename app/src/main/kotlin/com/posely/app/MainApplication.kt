package com.posely.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.posely.app.adapter.ActivityTracker
import com.posely.app.di.PoselyKoinApp
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.plugin.module.dsl.startKoin

/**
 * Starts DI once per process, registers the activity tracker port and provides
 * the app-wide Coil image loader for the online pose library.
 */
class MainApplication : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // Always light: dialogs, pickers and the AppCompat theme ignore the phone's dark mode.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        startKoin<PoselyKoinApp> {
            androidContext(this@MainApplication)
        }
        registerActivityLifecycleCallbacks(get<ActivityTracker>())
    }

    /**
     * Pose photos and ghosts never change at a given URL, so Coil keeps them on
     * disk (it ignores the server's cache headers by default) and the feed and
     * camera guide work offline for everything seen once.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder().maxSizePercent(context, 0.20).build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("pose_images"))
                    .maxSizeBytes(300L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
}

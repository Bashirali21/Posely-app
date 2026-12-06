package com.posely.app.di

import com.posely.core.remoteconfig.di.RemoteConfigModule
import com.posely.data.monetization.di.MonetizationDataModule
import com.posely.data.photos.di.PhotosDataModule
import com.posely.data.poses.di.PosesDataModule
import com.posely.data.settings.di.SettingsDataModule
import com.posely.data.templates.di.TemplatesDataModule
import com.posely.feature.camera.di.CameraFeatureModule
import com.posely.feature.home.di.HomeFeatureModule
import com.posely.feature.onboarding.di.OnboardingFeatureModule
import com.posely.feature.paywall.di.PaywallFeatureModule
import com.posely.feature.photos.di.PhotosFeatureModule
import com.posely.feature.poses.di.PosesFeatureModule
import com.posely.feature.settings.di.SettingsFeatureModule
import com.posely.feature.templates.di.TemplatesFeatureModule
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module

/** Composition-root bindings: host port adapters only. */
@Module
@ComponentScan("com.posely.app.adapter")
class AppModule

/** Aggregates every data and feature module. No business logic lives here. */
@KoinApplication(
    modules = [
        AppModule::class,
        RemoteConfigModule::class,
        SettingsDataModule::class,
        PosesDataModule::class,
        MonetizationDataModule::class,
        PhotosDataModule::class,
        TemplatesDataModule::class,
        OnboardingFeatureModule::class,
        HomeFeatureModule::class,
        PosesFeatureModule::class,
        CameraFeatureModule::class,
        PaywallFeatureModule::class,
        PhotosFeatureModule::class,
        SettingsFeatureModule::class,
        TemplatesFeatureModule::class,
    ],
)
object PoselyKoinApp

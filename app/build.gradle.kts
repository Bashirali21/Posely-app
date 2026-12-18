plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.kotlin.serialization)
}

// Remote Config needs app/google-services.json from the Firebase console.
// Without it the build still works and the app runs on in-app defaults.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

android {
    assetPacks += listOf(":nsfwpack")
    namespace = "com.posely.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.posely.posecamera"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.1"
        // Google's public AdMob test app id. Replace with yours before release.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(projects.core.mvi)
    implementation(projects.core.designsystem)
    implementation(projects.core.analytics)
    implementation(projects.core.remoteconfig)
    implementation(projects.data.settings)
    implementation(projects.data.poses)
    implementation(projects.data.monetization)
    implementation(projects.data.photos)
    implementation(projects.data.templates)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.home)
    implementation(projects.feature.poses)
    implementation(projects.feature.camera)
    implementation(projects.feature.paywall)
    implementation(projects.feature.photos)
    implementation(projects.feature.settings)
    implementation(projects.feature.templates)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
}

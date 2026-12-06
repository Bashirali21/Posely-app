plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
}

android {
    namespace = "com.posely.core.remoteconfig"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}

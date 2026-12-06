plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.posely.data.poses"
}

dependencies {
    implementation(projects.core.error)
    implementation(libs.androidx.datastore.preferences)
    implementation(projects.core.remoteconfig)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}

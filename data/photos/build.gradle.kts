plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.posely.data.photos"
}

dependencies {
    implementation(projects.core.error)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}

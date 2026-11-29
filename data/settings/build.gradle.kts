plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
}

android {
    namespace = "com.posely.data.settings"
}

dependencies {
    implementation(projects.core.error)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}

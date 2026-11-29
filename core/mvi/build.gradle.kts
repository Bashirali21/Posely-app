plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.android.compose)
}

android {
    namespace = "com.posely.core.mvi"
}

dependencies {
    api(projects.core.error)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
}

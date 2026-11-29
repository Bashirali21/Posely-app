plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.android.compose)
}

android {
    namespace = "com.posely.designsystem"
}

dependencies {
    api(projects.core.error)
    api(platform(libs.compose.bom))
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.compose.ui.graphics)
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.coil.compose)
}

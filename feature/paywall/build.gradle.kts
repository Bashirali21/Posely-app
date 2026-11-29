plugins {
    alias(libs.plugins.posely.android.feature)
}

android {
    namespace = "com.posely.feature.paywall"
}

dependencies {
    implementation(projects.core.mvi)
    implementation(projects.core.analytics)
    implementation(projects.core.designsystem)
    implementation(projects.data.monetization)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
    implementation(libs.koin.core.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.savedstate)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.coroutines.core)

}

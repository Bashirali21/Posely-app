plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.posely.data.monetization"
}

dependencies {
    implementation(projects.core.error)
    implementation(libs.androidx.datastore.preferences)
    implementation(projects.core.remoteconfig)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.billing)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}

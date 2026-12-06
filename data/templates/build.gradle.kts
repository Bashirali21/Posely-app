plugins {
    alias(libs.plugins.posely.android.library)
    alias(libs.plugins.posely.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.posely.data.templates"
}

dependencies {
    implementation(projects.core.error)
    implementation(projects.core.remoteconfig)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.litert)
    implementation(libs.play.asset.delivery)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
}
dependencies { testImplementation("junit:junit:4.13.2") }

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

/**
 * Base plugin for every Android library module.
 *
 * Owns SDK levels and the Java toolchain; module build files hold only the
 * plugin alias, their namespace and their dependencies. AGP 9 compiles
 * Kotlin itself, so no Kotlin Android plugin is applied.
 */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.library")
            extensions.configure<LibraryExtension> {
                // Compose 1.12 (BOM 2026.08.00) requires compileSdk 37.
                compileSdk = 37
                defaultConfig {
                    minSdk = 26
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }
        }
    }
}

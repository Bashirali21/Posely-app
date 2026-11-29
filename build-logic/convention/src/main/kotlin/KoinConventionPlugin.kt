import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply

/**
 * Applies the Koin compiler plugin (annotations flavour).
 * Requires Kotlin 2.3.20 or newer; the catalog pins 2.4.20.
 */
class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "io.insert-koin.compiler.plugin")
        }
    }
}

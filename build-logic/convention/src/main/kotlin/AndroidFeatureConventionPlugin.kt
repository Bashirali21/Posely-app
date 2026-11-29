import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply

/** Library + Compose + Koin for every :feature:* module. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "posely.android.library")
            apply(plugin = "posely.android.compose")
            apply(plugin = "posely.koin")
            apply(plugin = "org.jetbrains.kotlin.plugin.serialization")
        }
    }
}

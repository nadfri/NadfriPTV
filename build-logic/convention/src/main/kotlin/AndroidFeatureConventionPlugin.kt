import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.library
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/**
 * A screen module: Android library + Compose + Hilt + the design system.
 * Enforces the rule that a feature never depends on another feature.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("nadfriptv.android.library")
        pluginManager.apply("nadfriptv.android.compose")
        pluginManager.apply("nadfriptv.hilt")
        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:model"))
            add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
            add("testImplementation", libs.library("turbine"))
            add("testImplementation", project(":core:testing"))
        }
        forbidFeatureToFeatureDependencies()
    }

    private fun Project.forbidFeatureToFeatureDependencies() {
        val self = path
        configurations.configureEach {
            dependencies.withType<ProjectDependency>().configureEach {
                if (path.startsWith(":feature:") && path != self) {
                    throw GradleException("$self must not depend on $path: features only talk through :app navigation.")
                }
            }
        }
    }
}

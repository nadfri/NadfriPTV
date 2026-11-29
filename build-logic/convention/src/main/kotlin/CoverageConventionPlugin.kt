import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.pluginId
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Kover with the coverage floor of AGENTS.md (≥ 80 % of lines). The verification command
 * (`testDebugUnitTest`) also checks the floor, so CI fails when coverage drops.
 */
class CoverageConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("kover"))
            extensions.configure<KoverProjectExtension> {
                reports {
                    verify {
                        rule("Line coverage") { minBound(MIN_LINE_COVERAGE) }
                    }
                }
            }
            tasks.matching { it.name == "testDebugUnitTest" }.configureEach { dependsOn("koverVerify") }
        }
    }

    private companion object {
        const val MIN_LINE_COVERAGE = 80
    }
}

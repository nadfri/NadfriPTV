import io.github.nadfri.nadfriptv.buildlogic.configureKotlinJvm
import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.library
import io.github.nadfri.nadfriptv.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Pure Kotlin module (no Android): fast JVM tests. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        pluginManager.apply("nadfriptv.quality")
        configureKotlinJvm()
        dependencies {
            add("testImplementation", libs.library("junit4"))
            add("testImplementation", libs.library("truth"))
            add("testImplementation", libs.library("kotlinx-coroutines-test"))
        }
        // Same verification command for every module: ./gradlew testDebugUnitTest
        tasks.register("testDebugUnitTest") {
            group = "verification"
            description = "Alias of test, so JVM modules run with the Android modules' command."
            dependsOn("test")
        }
        Unit
    }
}

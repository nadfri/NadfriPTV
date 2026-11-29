import com.android.build.api.dsl.LibraryExtension
import io.github.nadfri.nadfriptv.buildlogic.AndroidSdk
import io.github.nadfri.nadfriptv.buildlogic.configureKotlinAndroid
import io.github.nadfri.nadfriptv.buildlogic.defaultNamespace
import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.library
import io.github.nadfri.nadfriptv.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))
        pluginManager.apply("nadfriptv.quality")
        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            namespace = defaultNamespace()
            lint.targetSdk = AndroidSdk.TARGET
            testOptions.targetSdk = AndroidSdk.TARGET
        }
        dependencies {
            add("testImplementation", libs.library("junit4"))
            add("testImplementation", libs.library("truth"))
            add("testImplementation", libs.library("kotlinx-coroutines-test"))
        }
    }
}

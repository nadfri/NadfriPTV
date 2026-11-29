import com.android.build.api.dsl.ApplicationExtension
import io.github.nadfri.nadfriptv.buildlogic.AndroidSdk
import io.github.nadfri.nadfriptv.buildlogic.configureKotlinAndroid
import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))
        pluginManager.apply("nadfriptv.quality")
        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            namespace = AndroidSdk.APPLICATION_ID
            defaultConfig.applicationId = AndroidSdk.APPLICATION_ID
            defaultConfig.targetSdk = AndroidSdk.TARGET
        }
    }
}

import androidx.room.gradle.RoomExtension
import io.github.nadfri.nadfriptv.buildlogic.libs
import io.github.nadfri.nadfriptv.buildlogic.library
import io.github.nadfri.nadfriptv.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import com.android.build.api.dsl.CommonExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Room with KSP; the schema of every version is exported to `schemas/` and committed (migration tests). */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        pluginManager.apply(libs.pluginId("room"))
        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }
        // Migration tests run under Robolectric and read the exported schemas as test assets.
        extensions.configure(CommonExtension::class.java) {
            sourceSets.getByName("test").assets.directories.add("$projectDir/schemas")
        }
        dependencies {
            add("implementation", libs.library("room-runtime"))
            add("implementation", libs.library("room-ktx"))
            add("ksp", libs.library("room-compiler"))
        }
    }
}

package io.github.nadfri.nadfriptv.benchmark

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File

/**
 * On a failure, keeps what the screen showed: a screenshot and the view tree, next to the benchmark's
 * own outputs (`/sdcard/Android/media/<benchmark package>/additional_test_output`), which Gradle pulls into
 * `benchmark/build/outputs/connected_android_test_additional_output`. Must run inside the benchmark rule,
 * before it cleans up.
 */
class FailureCapture : TestWatcher() {
    override fun failed(
        e: Throwable,
        description: Description,
    ) {
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val name = "${description.testClass.simpleName}_${description.methodName}-failure"
        runCatching { device.takeScreenshot(File(dir, "$name.png")) }
        runCatching { device.dumpWindowHierarchy(File(dir, "$name.xml")) }
    }
}

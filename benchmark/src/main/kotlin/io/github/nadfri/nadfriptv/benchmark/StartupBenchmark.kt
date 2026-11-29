package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold start budget: <= 1.5 s to the first usable screen (AGENTS.md).
 * Run on a TV device or emulator (see docs/PLAN.md for the exact command and ANDROID_SERIAL).
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartNoCompilation() = coldStart(CompilationMode.None())

    // Uses the Baseline Profile once one exists (plan step 11); until then, same as plain partial compilation.
    @Test
    fun coldStartPartial() = coldStart(CompilationMode.Partial(BaselineProfileMode.UseIfAvailable))

    private fun coldStart(mode: CompilationMode) =
        rule.measureRepeated(
            packageName = "io.github.nadfri.nadfriptv",
            metrics = listOf(StartupTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.COLD,
            compilationMode = mode,
        ) {
            pressHome()
            startActivityAndWait()
        }
}

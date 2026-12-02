package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.TraceSectionMetric.Mode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Browsing Home with the remote: along a row, then down to the next ones, as a viewer looks for
 * something to watch. Besides the frames, the composing, layout and drawing are timed by name.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class HomeBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun browseRows() =
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()) + sections(),
            iterations = 5,
            startupMode = null,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.UseIfAvailable),
            setupBlock = { startOnHome() },
        ) {
            browseHomeRows(ROWS, STEPS_IN_ROW)
        }

    private fun sections() =
        listOf(
            "Recomposer:recompose",
            "Compose:recompose",
            "Compose:applyChanges",
            "AndroidOwner:measureAndLayout",
            "AndroidOwner:draw",
            "TextAnnotatedStringNode:measure",
        ).map { TraceSectionMetric(it, mode = Mode.Sum) } +
            TraceSectionMetric("Choreographer#doFrame%", label = "longestFrame", mode = Mode.Max)

    private companion object {
        const val ROWS = 4
        const val STEPS_IN_ROW = 5
    }
}

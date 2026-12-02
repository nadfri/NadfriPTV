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
 * Changing the category of Films, as a viewer does: the grid of posters is built again. Besides the
 * frames, each composable of a card is timed by name (composition tracing, benchmark build only), so a
 * slow change says where it went instead of being guessed by taking parts away.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class CategoryChangeBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun movieCategories() =
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()) + sections(),
            iterations = 5,
            startupMode = null,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.UseIfAvailable),
            setupBlock = {
                startOnHome()
                openMovies()
                // From the first poster, ◀ reaches the category column, on the selected one.
                device.waitForIdle()
                device.pressDPadLeft()
                device.waitForIdle()
            },
        ) {
            repeat(CHANGES) {
                device.pressDPadDown()
                device.pressDPadCenter()
                device.waitForIdle()
            }
        }

    /** Total time in the parts of a poster card, over the whole measure. */
    private fun sections() =
        listOf(
            "PosterGrid",
            "NpCard",
            "PosterBox",
            "CardTexts",
            "PosterMarks",
            "NpRemoteImage",
            "AsyncImage",
            "NpCategoryRow",
        ).map { TraceSectionMetric("%$it (%", label = it, mode = Mode.Sum) } +
            listOf(
                // Composing, building the nodes, laying out and measuring texts: where a change goes.
                "Recomposer:recompose",
                "Compose:recompose",
                "Compose:applyChanges",
                "AndroidOwner:measureAndLayout",
                "TextAnnotatedStringNode:measure",
                "AsyncImagePainter.onRemembered",
            ).map { TraceSectionMetric(it, mode = Mode.Sum) } +
            TraceSectionMetric("Choreographer#doFrame%", label = "longestFrame", mode = Mode.Max)

    private companion object {
        const val CHANGES = 6
    }
}

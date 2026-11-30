package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Scrolling budget: 60 fps, no frame over 32 ms at P95 (AGENTS.md). Moves down the channel list
 * of TV en direct and the poster grid of Films with the remote, as a viewer browses a category.
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun channelListWithProfile() = scrollChannels(CompilationMode.Partial(BaselineProfileMode.UseIfAvailable))

    @Test
    fun channelListWithoutProfile() = scrollChannels(CompilationMode.None())

    private fun scrollChannels(mode: CompilationMode) =
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 5,
            // No startup mode: COLD would kill the app between the setup and the measure.
            startupMode = null,
            compilationMode = mode,
            setupBlock = {
                startOnHome()
                openLive()
            },
        ) {
            repeat(CHANNEL_STEPS) { device.pressDPadDown() }
            device.waitForIdle()
        }

    @Test
    fun movieGridWithProfile() = scrollMovies(CompilationMode.Partial(BaselineProfileMode.UseIfAvailable))

    @Test
    fun movieGridWithoutProfile() = scrollMovies(CompilationMode.None())

    private fun scrollMovies(mode: CompilationMode) =
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 5,
            startupMode = null,
            compilationMode = mode,
            setupBlock = {
                startOnHome()
                openMovies()
            },
        ) {
            // 30 rows of 5 posters: past the first pages, so Paging loads more while scrolling.
            repeat(GRID_STEPS) { device.pressDPadDown() }
            device.waitForIdle()
        }

    private companion object {
        const val CHANNEL_STEPS = 40
        const val GRID_STEPS = 30
    }
}

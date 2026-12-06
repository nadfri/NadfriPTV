package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Zapping budget: ≤ 1 s from the key to the first image of the next channel (AGENTS.md). Opens a
 * channel of TV en direct, then presses ▲ like CH+; the app traces « NpZap » from the key to the
 * first rendered frame. The fake server serves its test video (tools/fake-xtream).
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class ZapBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun zapToNextChannel() =
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics =
                listOf(
                    TraceSectionMetric("NpZap", TraceSectionMetric.Mode.Average),
                    TraceSectionMetric("NpZap", TraceSectionMetric.Mode.Max),
                ),
            iterations = 5,
            startupMode = null,
            compilationMode = CompilationMode.Partial(),
            setupBlock = {
                startOnHome()
                openLive()
                device.pressDPadCenter()
                Thread.sleep(PLAY_WAIT_MS)
                device.pressDPadCenter()
                Thread.sleep(PLAY_WAIT_MS)
            },
        ) {
            repeat(ZAPS) {
                device.pressDPadUp()
                Thread.sleep(PLAY_WAIT_MS)
            }
        }

    private companion object {
        const val ZAPS = 3
        const val PLAY_WAIT_MS = 3_000L
    }
}

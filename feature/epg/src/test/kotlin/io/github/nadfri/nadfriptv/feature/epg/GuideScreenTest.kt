package io.github.nadfri.nadfriptv.feature.epg

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.guide.GuideWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuideScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val window = GuideWindow(0, GuideWindow.DEFAULT_SPAN_MS)
    private val journal = GuideProgram("info@0", "Journal", "L'essentiel", 0, 3_600_000, left = 0f, width = 0.4f)
    private val film = GuideProgram("info@1", "Film", null, 3_600_000, 9_000_000, left = 0.4f, width = 0.6f)
    private val state =
        GuideUiState(
            loading = false,
            categories = listOf(GuideCategory("info", "Info")),
            selectedCategory = "info",
            window = window,
            now = 600_000,
            nowLine = 600_000f / window.span,
            canGoBack = false,
            canGoForward = true,
            rows = listOf(GuideRow("info", 7, "Info 24", null, listOf(journal, film))),
            focused = FocusedProgram("Info 24", journal),
        )

    @OptIn(ExperimentalTestApi::class)
    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun aChannelWithoutProgrammeCanStillBeStartedFromTheGuide() {
        var played: Long? = null
        val bare =
            state.copy(
                categories = listOf(GuideCategory("sport", "Sport"), GuideCategory("info", "Info")),
                rows = listOf(GuideRow("info", 7, "Info 24", null, emptyList())),
                focused = null,
            )
        compose.setContent { NpTheme { GuideScreen(bare, GuideActions(onPlay = { played = it })) } }

        compose.onNodeWithText("Pas de programme").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(played).isEqualTo(7L)

        press(Key.DirectionLeft)
        compose.onNodeWithText("Info").assertIsFocused()
    }

    @Test
    fun withoutAnyChannelTheFocusLandsOnTheSelectedCategory() {
        val empty =
            state.copy(
                categories = listOf(GuideCategory("sport", "Sport"), GuideCategory("info", "Info")),
                rows = emptyList(),
                focused = null,
            )
        compose.setContent { NpTheme { GuideScreen(empty, GuideActions()) } }
        compose.onNodeWithText("Info").assertIsFocused()
    }

    @Test
    fun rightOnTheLastProgrammeMovesTheWindowAndOkPlaysTheChannel() {
        val focused = mutableListOf<String>()
        val shifts = mutableListOf<Int>()
        var played: Long? = null
        compose.setContent {
            NpTheme {
                GuideScreen(
                    state,
                    GuideActions(
                        onFocusProgram = { focused += it },
                        onShift = { shifts += it },
                        onPlay = { played = it },
                    ),
                )
            }
        }

        compose.onAllNodesWithText("Journal")[1].assertIsFocused()
        compose.onNodeWithText("EN COURS").assertExists()
        compose.onNodeWithText("L'essentiel").assertExists()

        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)

        assertThat(focused).containsExactly("info@0", "info@1").inOrder()
        assertThat(shifts).containsExactly(1)
        assertThat(played).isEqualTo(7)
    }

    @Test
    fun leftOnTheFirstProgrammeReachesTheCategoriesWhenTheWindowCannotGoBack() {
        val shifts = mutableListOf<Int>()
        var selected: String? = null
        compose.setContent {
            NpTheme {
                GuideScreen(
                    state,
                    GuideActions(onShift = { shifts += it }, onSelectCategory = { selected = it }),
                )
            }
        }

        press(Key.DirectionLeft)
        press(Key.DirectionCenter)

        assertThat(shifts).isEmpty()
        assertThat(selected).isEqualTo("info")
    }

    @Test
    fun dayTabsSelectADay() {
        var day: Int? = null
        compose.setContent { NpTheme { GuideScreen(state, GuideActions(onSelectDay = { day = it })) } }

        compose.onNodeWithText("Demain").requestFocus()
        press(Key.DirectionCenter)

        assertThat(day).isEqualTo(1)
    }
}

package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.Quality
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LiveScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val stade =
        LiveChannel(
            "stade",
            channelId = 2,
            name = "Stade 1",
            number = 201,
            logoUrl = null,
            quality = Quality.UHD,
            current = ProgramInfo("Demi-finale", 0, 3_600_000, "Retour"),
            next = ProgramInfo("Le Débrief", 3_600_000, 7_200_000, null),
            progress = 0.5f,
        )
    private val arena =
        stade.copy(
            key = "arena",
            channelId = 3,
            name = "Arena",
            current = null,
            next = null,
            progress = null,
        )

    @OptIn(ExperimentalTestApi::class)
    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun opensOnTheFirstChannelAndOkPlaysTheFocusedOne() {
        val focused = mutableListOf<String>()
        var played: Long? = null
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(
                        loading = false,
                        categories = listOf(LiveCategory("sport", "Sport"), LiveCategory("info", "Info")),
                        selectedCategory = "sport",
                        channels = listOf(stade, arena),
                        preview = stade,
                    ),
                    onSelectCategory = {},
                    onFocusChannel = { focused += it },
                    onPlay = { played = it },
                )
            }
        }

        compose.onNodeWithText("Sport · 2 chaînes").assertExists()
        compose.onNodeWithText("EN DIRECT").assertExists()
        compose.onNodeWithText("4K").assertExists()
        compose.onNodeWithText("Le Débrief").assertExists()
        compose.onAllNodesWithText("Stade 1")[0].assertIsFocused()

        press(Key.DirectionDown)
        press(Key.DirectionCenter)

        assertThat(focused).containsExactly("stade", "arena").inOrder()
        assertThat(played).isEqualTo(3)
    }

    @Test
    fun `back from a full screen where the user zapped, the focus is on the channel now playing`() {
        val channels = (1L..30L).map { arena.copy(key = "c$it", channelId = it, name = "Canal $it") }
        var video by mutableStateOf<LiveVideoPreview?>(LiveVideoPreview(1, "Canal 1", canExpand = true) {})
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(
                        loading = false,
                        categories = listOf(LiveCategory("sport", "Sport")),
                        selectedCategory = "sport",
                        channels = channels,
                    ),
                    onSelectCategory = {},
                    onFocusChannel = {},
                    onPlay = {},
                    video = video,
                )
            }
        }
        compose.onAllNodesWithText("Canal 1")[0].assertIsFocused()

        video = null // the full screen covers the list
        compose.waitForIdle()
        video = LiveVideoPreview(24, "Canal 24", canExpand = true) {}

        compose.onAllNodesWithText("Canal 24")[0].assertIsFocused()
    }

    @Test
    fun `the favorites category is uppercase without changing provider names`() {
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(
                        loading = false,
                        categories =
                            listOf(
                                LiveCategory("@favorites", "", isFavorites = true),
                                LiveCategory("sport", "Sport"),
                            ),
                        selectedCategory = "@favorites",
                        channels = listOf(stade),
                        preview = stade,
                    ),
                    onSelectCategory = {},
                    onFocusChannel = {},
                    onPlay = {},
                )
            }
        }

        compose.onNodeWithText("FAVORIS", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("FAVORIS · 1 chaîne").assertExists()
        compose.onNodeWithText("Sport").assertExists()
    }

    @Test
    fun leftReachesTheCategoriesAndOkSelectsOne() {
        var selected: String? = null
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(
                        loading = false,
                        categories = listOf(LiveCategory("sport", "Sport"), LiveCategory("info", "Info")),
                        selectedCategory = "sport",
                        channels = listOf(arena),
                        preview = arena,
                    ),
                    onSelectCategory = { selected = it },
                    onFocusChannel = {},
                    onPlay = {},
                )
            }
        }

        compose.onNodeWithText("Pas de programme pour cette chaîne").assertExists()
        press(Key.DirectionLeft)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)

        assertThat(selected).isEqualTo("info")
    }

    @Test
    fun anEmptyPlaylistSaysSo() {
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(loading = false),
                    onSelectCategory = {},
                    onFocusChannel = {},
                    onPlay = {},
                )
            }
        }
        compose.onNodeWithText("Aucune chaîne dans cette playlist.").assertExists()
    }

    @Test
    fun anEmptyPlaylistSaysSoEvenWithTheFavorisCategory() {
        val favoris = LiveCategory("favoris", "", isFavorites = true)
        compose.setContent {
            NpTheme {
                LiveScreen(
                    LiveUiState(loading = false, categories = listOf(favoris), selectedCategory = favoris.key),
                    onSelectCategory = {},
                    onFocusChannel = {},
                    onPlay = {},
                )
            }
        }
        compose.onNodeWithText("Aucune chaîne dans cette playlist.").assertExists()
    }
}

package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.designsystem.component.NP_MORE_BELOW_TAG
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavItem
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavigationScaffold
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.NameMarks
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.text.NumberFormat
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val hero =
        ResumeCard(
            HomeTarget.Episode(7, 70),
            "Atlas",
            EpisodeLabel(2, 4, "Brume"),
            posterUrl = null,
            rating = 7.9f,
            progress = 0.6f,
            remainingMs = 18 * 60_000L,
            watchedAt = NOW - 25 * 60_000L,
        )

    private fun poster(id: Long, rating: Float? = null) = PosterCard(HomeTarget.Movie(id), "Film $id", null, rating)

    private fun movies(ranking: TitleRanking, vararg cards: PosterCard) =
        TitleRow(ranking, ContentType.MOVIE, cards.toList())

    private fun show(
        state: HomeUiState,
        onPlay: (HomeTarget, Boolean) -> Unit = { _, _ -> },
        onOpen: (HomeTarget) -> Unit = {},
        onUpdate: () -> Unit = {},
        onSeeAll: (TitleRanking, ContentType) -> Unit = { _, _ -> },
    ) {
        compose.setContent { NpTheme { HomeScreen(state, onUpdate, onOpen, onPlay, onSeeAll = onSeeAll) } }
    }

    @Test
    fun aCardWearsTheLanguageAndQualityOfItsName_notTheInterfaceLanguage() {
        val foreign = poster(1, rating = 7.9f).copy(marks = NameMarks(listOf("4K"), "EG"))
        val french = poster(2).copy(marks = NameMarks(language = "FR"))
        show(
            HomeUiState(
                loading = false,
                now = NOW,
                titleRows = listOf(movies(TitleRanking.NEWEST, foreign, french)),
            ),
        )

        compose.onNodeWithText("EG").assertExists()
        compose.onNodeWithText("4K").assertExists()
        compose.onNodeWithText("FR").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun opensOnResumeThenTheRowsAreReachedWithDown() {
        var played: Pair<HomeTarget, Boolean>? = null
        var opened: HomeTarget? = null
        show(
            HomeUiState(
                loading = false,
                update = UpdateState.Idle(lastSyncAt = NOW - 3 * 3_600_000L),
                now = NOW,
                resume = listOf(hero),
                titleRows = listOf(movies(TitleRanking.NEWEST, poster(1), poster(2, rating = 7.44f))),
            ),
            onPlay = { target, fromStart -> played = target to fromStart },
            onOpen = { opened = it },
        )

        compose.onNodeWithText("Mis à jour il y a 3 h").assertExists()
        compose.onNodeWithText("Dernier regardé · il y a 25 min").assertExists()
        compose.onNodeWithText("Saison 2 · Épisode 4 « Brume »").assertExists()
        compose.onNodeWithText("Il reste 18 min").assertExists()
        compose.onNodeWithText("7,4").assertExists()
        compose.onNodeWithText("Reprendre").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(played).isEqualTo(HomeTarget.Episode(7, 70) to false)

        // Down goes to the row below, under the last thing watched.
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(opened).isEqualTo(HomeTarget.Movie(1))
    }

    @Test
    fun `a card of the « Continuer » row says what is left in a few words`() {
        val older = hero.copy(watchedAt = NOW - 3_600_000L, remainingMs = 14 * 60_000L)
        show(HomeUiState(loading = false, now = NOW, resume = listOf(hero, older)))

        compose.onNodeWithText("S2 É4 · 14 min", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a card of the « Continuer » row wears what came out in its series`() {
        val older = hero.copy(newEpisodes = NewEpisodesBadge.Episodes(3), watchedAt = NOW - 3_600_000L)
        show(HomeUiState(loading = false, now = NOW, resume = listOf(hero, older)))

        compose.onNodeWithText("3 nouveaux épisodes", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `without anything to resume, the new episodes row comes first and opens its series`() {
        var opened: HomeTarget? = null
        val news = NewEpisodesCard(8, "Les Veilleurs", null, 7.9f, NewEpisodesBadge.NewSeason(3), 3, 1)
        show(
            HomeUiState(
                loading = false,
                now = NOW,
                newEpisodes = listOf(news),
                titleRows = listOf(movies(TitleRanking.NEWEST, poster(1))),
            ),
            onOpen = { opened = it },
        )

        compose.onNodeWithText("Nouveaux épisodes").assertExists()
        compose.onNodeWithText("Saison 3 disponible", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("S3 É1 à voir", useUnmergedTree = true).assertExists()
        compose.waitForIdle()
        press(Key.DirectionCenter)
        assertThat(opened).isEqualTo(HomeTarget.Series(8))
    }

    @Test
    fun leftFromResumeOpensTheRailRatherThanTheCardBelow() {
        val items = listOf(NpNavItem("home", "Accueil", NpIcons.Home), NpNavItem("movies", "Films", NpIcons.Movies))
        val state =
            HomeUiState(
                loading = false,
                now = NOW,
                resume = listOf(hero, hero.copy(target = HomeTarget.Movie(8), title = "Brume")),
            )
        compose.setContent {
            NpTheme {
                NpNavigationScaffold(items, "home", onSelect = {}, appName = "NadfriPTV") {
                    HomeScreen(state, {}, {}, { _, _ -> })
                }
            }
        }
        compose.onNodeWithText("Reprendre").assertIsFocused()

        press(Key.DirectionLeft)

        compose.onNodeWithContentDescription("Accueil").assertIsFocused()
    }

    @Test
    fun withoutHistoryTheFirstNewTitleHasTheFocus() {
        val series =
            TitleRow(
                TitleRanking.NEWEST,
                ContentType.SERIES,
                listOf(PosterCard(HomeTarget.Series(5), "Série 5", null, null)),
            )
        show(
            HomeUiState(
                loading = false,
                now = NOW,
                titleRows = listOf(series, movies(TitleRanking.TOP_RATED, poster(2, 9f))),
            ),
        )

        compose.onNodeWithText("Série 5").assertIsFocused()
        compose.onNodeWithText("Nouvelles séries").assertExists()
        compose.onNodeWithText("Films les mieux notés").assertExists()
    }

    @Test
    fun voirToutEndsTheRowOfTitlesAndOpensItsRanking() {
        val asked = mutableListOf<Pair<TitleRanking, ContentType>>()
        show(
            HomeUiState(loading = false, now = NOW, titleRows = listOf(movies(TitleRanking.TOP_RATED, poster(2, 9f)))),
            onSeeAll = { ranking, type -> asked += ranking to type },
        )

        press(Key.DirectionRight)
        compose.onNodeWithText("Voir tout").assertIsFocused()
        press(Key.DirectionCenter)

        assertThat(asked).containsExactly(TitleRanking.TOP_RATED to ContentType.MOVIE)
    }

    @Test
    fun voirToutSaysHowManyTitlesTheFullListHolds() {
        val films = movies(TitleRanking.NEWEST, poster(1)).copy(next = listOf(null, null), total = 128)
        // Before its count is known, a card says nothing rather than « 0 séries ».
        val series = TitleRow(TitleRanking.TOP_RATED, ContentType.SERIES, listOf(poster(3)))
        show(HomeUiState(loading = false, now = NOW, titleRows = listOf(films, series)))

        compose.onAllNodesWithText("Voir tout").assertCountEquals(2)
        compose.onNodeWithText("128 films").assertExists()
        compose.onAllNodesWithText("série", substring = true).assertCountEquals(0)
    }

    @Test
    fun `the update line shows the sync, the button keeps the focus while it runs and asks only once`() {
        var updates = 0
        var state by mutableStateOf(HomeUiState(loading = false, now = NOW))
        compose.setContent {
            NpTheme { HomeScreen(state, { updates++ }, {}, { _, _ -> }, onSeeAll = { _, _ -> }) }
        }
        compose.onNodeWithText("Pas encore mis à jour").assertExists()
        compose.onNodeWithText("Aucun film", substring = true).assertExists()
        compose.onNodeWithText("Mettre à jour").performKeyInputOk()
        assertThat(updates).isEqualTo(1)

        state = state.copy(update = UpdateState.WaitingForNetwork)
        compose.onNodeWithText("En attente du réseau…").assertExists()

        state =
            state.copy(
                update =
                    UpdateState.Running(
                        SyncProgress(live = TypeProgress.Done(1240, 12), movies = TypeProgress.Running(3120)),
                    ),
            )
        val n = NumberFormat.getIntegerInstance(Locale.FRENCH)
        compose
            .onNodeWithText("Chaînes ✓ ${n.format(1240)} · Films ${n.format(3120)}… · Séries en attente")
            .assertExists()
        compose.onNodeWithText("En cours…").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(updates).isEqualTo(1)
    }

    @Test
    fun `the update line says what the last update brought, or why it failed and offers to try again`() {
        var updates = 0
        var state by mutableStateOf(
            HomeUiState(
                loading = false,
                now = NOW,
                update = UpdateState.Idle(NOW - 60_000L, SyncNews(movies = 12, series = 1)),
            ),
        )
        compose.setContent {
            NpTheme { HomeScreen(state, { updates++ }, {}, { _, _ -> }, onSeeAll = { _, _ -> }) }
        }
        compose.onNodeWithText("Mis à jour il y a 1 min · 12 nouveaux films, 1 nouvelle série").assertExists()

        state = state.copy(update = UpdateState.Idle(NOW - 60_000L, SyncNews()))
        compose.onNodeWithText("Mis à jour il y a 1 min · rien de nouveau").assertExists()

        state = state.copy(update = UpdateState.Failed(SyncError.ACCOUNT_EXPIRED))
        compose.onNodeWithText("La dernière mise à jour a échoué").assertExists()
        compose.onNodeWithText("Cet abonnement a expiré. Contactez votre fournisseur.").assertExists()
        compose.onNodeWithText("Réessayer").performKeyInputOk()
        assertThat(updates).isEqualTo(1)
    }

    @Test
    fun `a small arrow says that rows remain below the screen, not when all of Home fits`() {
        var state by mutableStateOf(HomeUiState(loading = false, now = NOW))
        compose.setContent { NpTheme { HomeScreen(state, {}, {}, { _, _ -> }) } }
        compose.onNodeWithTag(NP_MORE_BELOW_TAG).assertDoesNotExist()

        state =
            state.copy(
                titleRows =
                    TitleRanking.entries.flatMap { ranking ->
                        ContentType.entries.map { type -> TitleRow(ranking, type, listOf(poster(1), poster(2))) }
                    },
            )
        compose.onNodeWithTag(NP_MORE_BELOW_TAG).assertExists()
    }

    private fun SemanticsNodeInteraction.performKeyInputOk() {
        requestFocus()
        press(Key.DirectionCenter)
    }

    private companion object {
        const val NOW = 100_000_000L
    }
}

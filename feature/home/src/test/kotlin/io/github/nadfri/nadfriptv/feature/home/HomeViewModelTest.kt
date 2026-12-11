package io.github.nadfri.nadfriptv.feature.home

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.data.repository.SeeAllCounts
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewTitlesRepository
import io.github.nadfri.nadfriptv.core.ui.NameMarks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val salon = Playlist(id = 3, name = "Salon", kind = PlaylistKind.XTREAM, lastSyncAt = 1_000)
    private val browse = FakeBrowse()
    private val sync = FakeSync()
    private val newEpisodes = FakeNewEpisodesRepository()
    private val newTitles = FakeNewTitlesRepository()

    private fun viewModel() = HomeViewModel(browse, sync, newEpisodes, newTitles) { NOW }

    private fun movie(id: Long, rating: Float? = null) =
        Movie(id, 3, "Film $id", null, "http://example.test/$id.jpg", rating, null, id, StreamLocator.Direct("x"))

    @Test
    fun `without an active playlist the screen is empty, not loading`() =
        runTest {
            viewModel().uiState.test {
                assertThat(awaitItem().loading).isTrue()
                val state = awaitItem()
                assertThat(state.loading).isFalse()
                assertThat(state.isEmpty).isTrue()
            }
        }

    @Test
    fun `rows come from the active playlist, the hero is the latest resumable item`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val series = Series(7, 3, "Atlas", null, null, 7.9f, null, 5)
            val episode = Episode(70, 7, season = 2, number = 4, "Brume", 3_000, null, StreamLocator.Direct("x"))
            browse.home.value =
                HomeContent(
                    history =
                        listOf(
                            HistoryEntry.EpisodeEntry(
                                series,
                                episode,
                                PlaybackPosition(ContentType.SERIES, 70, 1_920_000, 3_000_000, updatedAt = NOW - 1),
                            ),
                            HistoryEntry.MovieEntry(
                                movie(1),
                                PlaybackPosition(ContentType.MOVIE, 1, 5_000, 6_000_000, updatedAt = NOW - 2),
                            ),
                        ),
                    newMovies = listOf(movie(1), movie(2)),
                    topMovies = listOf(movie(2, rating = 8.5f), movie(1, rating = 0f)),
                )

            viewModel().uiState.test {
                skipItems(1)
                val state = awaitItem()
                assertThat(state.update).isEqualTo(UpdateState.Idle(lastSyncAt = 1_000))
                assertThat(state.now).isEqualTo(NOW)
                val hero = state.resume.single()
                assertThat(hero.target).isEqualTo(HomeTarget.Episode(seriesId = 7, episodeId = 70))
                assertThat(hero.episode).isEqualTo(EpisodeLabel(2, 4, "Brume"))
                assertThat(hero.remainingMs).isEqualTo(1_080_000)
                assertThat(hero.progress).isWithin(0.001f).of(0.64f)
                assertThat(state.cards(TitleRanking.NEWEST, ContentType.MOVIE).map { it.target })
                    .containsExactly(HomeTarget.Movie(2), HomeTarget.Movie(1))
                assertThat(state.cards(TitleRanking.TOP_RATED, ContentType.MOVIE).single().rating).isEqualTo(8.5f)
            }
            assertThat(browse.homeRequests).containsExactly(3L to ROW_SIZE)
        }

    @Test
    fun `the see all card piles the next posters of its row and counts the new titles it lists, not the catalogue`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            browse.home.value =
                HomeContent(
                    newMovies = (9L downTo 1L).map { movie(it) },
                    seeAll = SeeAllCounts(movies = 12_480),
                )

            viewModel().uiState.test {
                skipItems(1)
                val row = awaitItem().titleRows.single()
                assertThat(
                    row.cards.map { it.target },
                ).containsExactly(*(9L downTo 4L).map { HomeTarget.Movie(it) }.toTypedArray())
                assertThat(row.next)
                    .containsExactly(
                        "http://example.test/3.jpg",
                        "http://example.test/2.jpg",
                        "http://example.test/1.jpg",
                    ).inOrder()
                assertThat(row.total).isEqualTo(HomeRows.NEWEST_LIMIT)
            }
        }

    @Test
    fun `series rows come before film rows, new then best rated, each with one kind of title`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val series = Series(7, 3, "Atlas", null, null, 8.9f, null, 5)
            browse.home.value =
                HomeContent(
                    newMovies = listOf(movie(1)),
                    newSeries = listOf(series),
                    topMovies = listOf(movie(1, rating = 8.5f)),
                    topSeries = listOf(series),
                )

            viewModel().uiState.test {
                skipItems(1)
                val rows = awaitItem().titleRows
                assertThat(rows.map { it.ranking to it.type })
                    .containsExactly(
                        TitleRanking.NEWEST to ContentType.SERIES,
                        TitleRanking.TOP_RATED to ContentType.SERIES,
                        TitleRanking.NEWEST to ContentType.MOVIE,
                        TitleRanking.TOP_RATED to ContentType.MOVIE,
                    ).inOrder()
                assertThat(
                    rows
                        .take(2)
                        .flatMap { it.cards }
                        .map { it.target }
                        .toSet(),
                ).containsExactly(HomeTarget.Series(7))
            }
        }

    @Test
    fun `update now syncs the active playlist and the line follows the sync`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val viewModel = viewModel()

            viewModel.uiState.test {
                skipItems(1)
                assertThat(awaitItem().update.busy).isFalse()

                viewModel.onUpdateNow()
                advanceUntilIdle()
                assertThat(sync.started.map { it.id }).containsExactly(3L)

                sync.status.value = SyncStatus.Queued
                assertThat(awaitItem().update).isEqualTo(UpdateState.WaitingForNetwork)

                val progress = SyncProgress(live = TypeProgress.Done(1240, 12), movies = TypeProgress.Running(3120))
                sync.status.value = SyncStatus.Running(progress)
                assertThat(awaitItem().update).isEqualTo(UpdateState.Running(progress))

                sync.status.value = SyncStatus.Failed(SyncError.ACCOUNT_EXPIRED, SyncProgress())
                assertThat(awaitItem().update).isEqualTo(UpdateState.Failed(SyncError.ACCOUNT_EXPIRED))

                sync.status.value = SyncStatus.Succeeded(SyncProgress(), SyncNews(movies = 12, series = 3))
                assertThat(awaitItem().update).isEqualTo(UpdateState.Idle(1_000, SyncNews(movies = 12, series = 3)))
            }
        }

    @Test
    fun `an episode card says what came out since in its series`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val series = Series(7, 3, "Atlas", null, null, 7.9f, null, 5)
            val episode = Episode(70, 7, season = 2, number = 4, "Brume", 3_000, null, StreamLocator.Direct("x"))
            val position = PlaybackPosition(ContentType.SERIES, 70, 1_920_000, 3_000_000, updatedAt = NOW - 1)
            browse.home.value = HomeContent(history = listOf(HistoryEntry.EpisodeEntry(series, episode, position)))
            newEpisodes.series.value = listOf(series)
            newEpisodes.bySeries.value = mapOf(7L to NewEpisodes(setOf(EpisodeKey(2, 5)), setOf(1, 2), NOW))

            viewModel().uiState.test {
                skipItems(1)
                assertThat(awaitItem().resume.single().newEpisodes)
                    .isEqualTo(NewEpisodesBadge.OneEpisode(EpisodeKey(2, 5)))

                newEpisodes.launched(7, EpisodeKey(2, 5))
                assertThat(awaitItem().resume.single().newEpisodes).isNull()
            }
        }

    @Test
    fun `Nouveau marks what the last updates brought, episode news the followed series, never both`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val fresh = Series(7, 3, "Atlas", null, null, 7.9f, null, NOW - 1)
            val followed = fresh.copy(id = 8, name = "Les Veilleurs")
            val season = EpisodeKey(3, 1)
            browse.home.value =
                HomeContent(
                    newSeries = listOf(fresh, followed),
                    topSeries = listOf(followed),
                    newMovies = listOf(movie(8)),
                )
            // Both appeared in an update, the provider's dates do not matter; film 8 too, with the id of a series.
            newTitles.series.value = setOf(fresh.id, followed.id)
            newTitles.movies.value = setOf(8)
            newEpisodes.followed.value = setOf(followed.id)
            newEpisodes.series.value = listOf(followed)
            newEpisodes.bySeries.value = mapOf(followed.id to NewEpisodes(setOf(season), setOf(1, 2), NOW))

            viewModel().uiState.test {
                skipItems(1)
                val state = awaitItem()
                val newest = state.cards(TitleRanking.NEWEST, ContentType.SERIES)
                assertThat(newest.filter { it.isNew }.map { it.target }).containsExactly(HomeTarget.Series(7))
                assertThat(newest.filter { it.newEpisodes != null }.map { it.target })
                    .containsExactly(HomeTarget.Series(8))
                assertThat(state.cards(TitleRanking.TOP_RATED, ContentType.SERIES).single().newEpisodes)
                    .isEqualTo(NewEpisodesBadge.NewSeason(3))
                assertThat(state.cards(TitleRanking.NEWEST, ContentType.MOVIE).single().isNew).isTrue()
            }
        }

    @Test
    fun `Home cards carry the quality and language of the provider's name, like the grids`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val foreign = Series(7, 3, "EG ★ Atlas [4K]", null, null, 7.9f, null, NOW - 1)
            browse.home.value = HomeContent(newSeries = listOf(foreign))

            viewModel().uiState.test {
                skipItems(1)
                val card = awaitItem().cards(TitleRanking.NEWEST, ContentType.SERIES).single()
                assertThat(card.title).isEqualTo("Atlas")
                assertThat(card.marks).isEqualTo(NameMarks(listOf("4K"), "EG"))
            }
        }

    @Test
    fun `followed series with something new get their row, except those already resumed`() =
        runTest {
            browse.session.value = BrowseSession(salon, UserPreferences(activePlaylistId = 3))
            val resumed = Series(7, 3, "Atlas", null, null, 7.9f, null, 5)
            val finished = Series(8, 3, "Les Veilleurs", null, "http://example.test/8.jpg", 0f, null, 5)
            val episode = Episode(70, 7, season = 2, number = 4, "Brume", 3_000, null, StreamLocator.Direct("x"))
            val position = PlaybackPosition(ContentType.SERIES, 70, 1_920_000, 3_000_000, updatedAt = NOW - 1)
            browse.home.value = HomeContent(history = listOf(HistoryEntry.EpisodeEntry(resumed, episode, position)))
            newEpisodes.series.value = listOf(resumed, finished)
            newEpisodes.bySeries.value =
                mapOf(
                    7L to NewEpisodes(setOf(EpisodeKey(2, 5)), setOf(1, 2), NOW),
                    8L to NewEpisodes(setOf(EpisodeKey(3, 2), EpisodeKey(3, 1)), setOf(1, 2), NOW - 10),
                )

            viewModel().uiState.test {
                skipItems(1)
                val card = awaitItem().newEpisodes.single()
                assertThat(card.seriesId).isEqualTo(8)
                assertThat(card.badge).isEqualTo(NewEpisodesBadge.NewSeason(3))
                assertThat(card.nextSeason to card.nextNumber).isEqualTo(3 to 1)
                assertThat(card.rating).isNull()
            }
        }

    private companion object {
        const val NOW = 10_000_000L
    }

    private fun HomeUiState.cards(ranking: TitleRanking, type: ContentType) =
        titleRows.single { it.ranking == ranking && it.type == type }.cards
}

package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.player.AudioTrack
import io.github.nadfri.nadfriptv.core.player.PlayerState
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import io.github.nadfri.nadfriptv.core.player.SubtitleTrack
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.testing.player.FakePlayerEngine
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakePlayerRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeTitleRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles

/** A movie, a series of three episodes and a live category with quality variants, all invented. */
internal class PlayerTestFixture {
    var now = 1_000_000L
    val clock = Clock { now }
    val titles =
        FakeTitleRepository().apply {
            movies.value = listOf(TestTitles.movie(1, "Ligne de fuite"))
            series.value = listOf(TestTitles.series(7, "Les Veilleurs du Nord"))
            episodes.value =
                listOf(
                    TestTitles.episode(71, 7, 1, 1, "Brume"),
                    TestTitles.episode(72, 7, 1, 2, "Le Signal"),
                    TestTitles.episode(81, 7, 2, 1, "Retour"),
                )
        }
    val browse =
        FakeBrowseRepository().apply {
            liveCategories.value =
                listOf(
                    TestTitles.category(ContentType.LIVE, "1", "Info HD"),
                    TestTitles.category(ContentType.LIVE, "2", "Info FHD"),
                )
            liveChannels.value =
                listOf(
                    TestTitles.channel(10, "Canal Un HD", "1"),
                    TestTitles.channel(11, "Canal Un FHD", "2"),
                    TestTitles.channel(20, "Canal Deux HD", "1"),
                    TestTitles.channel(30, "Canal Trois HD", "1"),
                )
        }
    val repository = FakePlayerRepository(titles).apply { channels.value = browse.liveChannels.value }
    val engine = FakePlayerEngine()
    var installed = emptyList<ExternalPlayerApp>()
    val relay = FakeStreamRelay()
    val newEpisodes = FakeNewEpisodesRepository()

    fun viewModel(request: PlayRequest?) =
        PlayerViewModel(
            request = request,
            appLanguage = "fr",
            loader = PlayableLoader(titles, browse, repository, newEpisodes),
            session = PlaybackSession(engine, repository, clock),
            repository = repository,
            players = { installed },
            handoff = ExternalHandoff(clock, relay),
        )

    fun playing(durationMs: Long, positionMs: Long) {
        engine.positionMs = positionMs
        engine.state.value =
            engine.state.value.copy(status = PlayerStatus.READY, playing = true, durationMs = durationMs)
    }

    fun tracks(audio: List<AudioTrack>, subtitles: List<SubtitleTrack>) {
        engine.state.value = PlayerState(status = PlayerStatus.READY, audioTracks = audio, subtitleTracks = subtitles)
    }

    companion object {
        const val MOVIE_URL = "http://stream.test/movie/http://example.test/movie/1.mkv"
        val VLC = ExternalPlayerApp("org.videolan.vlc", "VLC")
        val OTHER = ExternalPlayerApp("com.example.player", "Lecteur")
    }
}

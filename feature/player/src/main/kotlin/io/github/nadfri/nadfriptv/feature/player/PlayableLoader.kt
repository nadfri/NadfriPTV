package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.domain.browse.LiveBrowsing
import io.github.nadfri.nadfriptv.core.domain.browse.LiveZapping
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.nextEpisode
import io.github.nadfri.nadfriptv.core.domain.episodes.previousEpisode
import io.github.nadfri.nadfriptv.core.domain.playback.SpeedScope
import io.github.nadfri.nadfriptv.core.domain.quality.groupQualityVariants
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.PlayStart
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject

/** Reads from the local database what a [PlayRequest] stands for; null when it left the catalogue. */
internal class PlayableLoader
    @Inject
    constructor(
        private val titles: TitleRepository,
        private val browse: BrowseRepository,
        private val player: PlayerRepository,
        private val newEpisodes: NewEpisodesRepository,
    ) {
        suspend fun load(request: PlayRequest): Playable? =
            when (request) {
                is PlayRequest.Movie -> movie(request)
                is PlayRequest.Episode -> episode(request)
                is PlayRequest.Channel -> player.channel(request.channelId)?.let { channel(it) }
            }

        private suspend fun movie(request: PlayRequest.Movie): Playable? {
            val movie = titles.movie(request.movieId).first() ?: return null
            return Playable(
                request = request,
                playlistId = movie.playlistId,
                type = ContentType.MOVIE,
                contentId = movie.id,
                title = ProviderTitle.parse(movie.name).title,
                episode = null,
                stream = movie.stream,
                // Known once its sheet was opened: kept with the position of a player that gives none.
                durationHintMs = (titles.savedMovieDetails(movie.id)?.durationSeconds ?: 0) * MS_PER_SECOND,
                position = titles.position(ContentType.MOVIE, movie.id).first(),
                memory = SpeedScope.OfMovie(movie.id),
                previous = null,
                next = null,
                nextEpisode = null,
            )
        }

        private suspend fun episode(request: PlayRequest.Episode): Playable? {
            val series = titles.series(request.seriesId).first()
            val episodes = if (series == null) emptyList() else episodesOf(request.seriesId)
            val episode = episodes.firstOrNull { it.id == request.episodeId }
            if (series == null || episode == null) return null
            val key = episode.key()
            val previous = previousEpisode(episodes, key) { it.key() }
            val next = nextEpisode(episodes, key) { it.key() }
            // Launched, it is no longer new (SPEC-UX § 4).
            newEpisodes.launched(series.id, key)
            return Playable(
                request = request,
                playlistId = series.playlistId,
                type = ContentType.SERIES,
                contentId = episode.id,
                title = ProviderTitle.parse(series.name).title,
                episode = episode.label(),
                stream = episode.stream,
                durationHintMs = (episode.durationSeconds ?: 0) * MS_PER_SECOND,
                position = titles.position(ContentType.SERIES, episode.id).first(),
                memory = SpeedScope.OfSeries(series.id),
                // The next episodes always start from the beginning: their position is offered on the sheet.
                previous = previous?.let { PlayRequest.Episode(series.id, it.id, PlayStart.BEGINNING) },
                next = next?.let { PlayRequest.Episode(series.id, it.id, PlayStart.BEGINNING) },
                nextEpisode = next?.label(),
            )
        }

        /** Episodes are loaded when the sheet opens; a player opened from Home may come first. */
        private suspend fun episodesOf(seriesId: Long): List<Episode> {
            val stored = titles.episodes(seriesId).first()
            if (stored.isNotEmpty()) return stored
            val refreshed =
                try {
                    titles.refreshSeries(seriesId)
                    true
                } catch (_: IOException) {
                    false
                }
            return if (refreshed) titles.episodes(seriesId).first() else emptyList()
        }

        /** The channel, and the merged channel list of its category for zapping (SPEC-UX § 8). */
        private suspend fun channel(channel: Channel): Playable? {
            val channelId = channel.id
            val preferred = player.preferences.first().preferredQuality
            val groups = groupQualityVariants(zapList(channel)) { it.name }
            val group = groups.firstOrNull { g -> g.variants.any { it.first.id == channelId } } ?: return null
            return Playable(
                request = PlayRequest.Channel(channelId),
                playlistId = channel.playlistId,
                type = ContentType.LIVE,
                contentId = channel.id,
                title = group.displayName,
                episode = null,
                stream = channel.stream,
                durationHintMs = 0,
                position = null,
                memory = null,
                previous = LiveZapping.neighbor(groups, group, -1)?.let { PlayRequest.Channel(it.pick(preferred).id) },
                next = LiveZapping.neighbor(groups, group, 1)?.let { PlayRequest.Channel(it.pick(preferred).id) },
                nextEpisode = null,
                variants = group.variants.map { (variant, quality) -> variant.id to quality },
                channels =
                    groups.map {
                        ChannelOption(if (it === group) channelId else it.pick(preferred).id, it.displayName)
                    },
            )
        }

        private suspend fun zapList(channel: Channel): List<Channel> {
            val categories =
                LiveBrowsing.categories(
                    browse.liveCategories(channel.playlistId).first(),
                    browse.liveCategorySettings(channel.playlistId).first(),
                )
            val category = categories.firstOrNull { channel.categoryRemoteId in it.remoteIds } ?: return listOf(channel)
            return browse.channels(channel.playlistId, category.remoteIds).first().ifEmpty { listOf(channel) }
        }

        private fun Episode.key() = EpisodeKey(season, number)

        private fun Episode.label() = EpisodeLabel(season, number, ProviderTitle.episode(title))

        private companion object {
            const val MS_PER_SECOND = 1_000L
        }
    }

package io.github.nadfri.nadfriptv.core.network.m3u

import io.github.nadfri.nadfriptv.core.common.stableKey
import io.github.nadfri.nadfriptv.core.network.RemoteChannel
import io.github.nadfri.nadfriptv.core.network.RemoteEpisode
import io.github.nadfri.nadfriptv.core.network.RemoteMovie
import io.github.nadfri.nadfriptv.core.network.RemoteSeries

/** An M3U entry sorted into live channel, movie or series episode. */
sealed interface M3uItem {
    /** `group-title`, used as the category. */
    val group: String?

    data class Live(val channel: RemoteChannel, override val group: String?) : M3uItem

    data class Movie(val movie: RemoteMovie, override val group: String?) : M3uItem

    data class Episode(val series: RemoteSeries, val episode: RemoteEpisode, override val group: String?) : M3uItem
}

/**
 * Sorts M3U entries. M3U has no type field, so the link decides (`/movie/`, `/series/` folders of
 * Xtream-generated lists, or a video file extension), then a `S01E02` marker in the title.
 * Entries have no id either: the key is a stable hash of the link.
 */
object M3uClassifier {
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "flv", "webm", "mpg", "mpeg")
    private val episodeMarker = Regex("""(?i)\bS(\d{1,2})\s*[ ._-]?\s*E(\d{1,3})\b""")
    private val separators = charArrayOf(' ', '-', '|', ':', '.', '_')

    fun classify(entry: M3uEntry): M3uItem {
        val path =
            entry.url
                .substringAfter("://")
                .substringBefore('?')
                .lowercase()
        val folders = path.split('/')
        val extension = path.substringAfterLast('/').substringAfterLast('.', missingDelimiterValue = "")
        val marker = episodeMarker.find(entry.title)
        val isVod = "movie" in folders || "series" in folders || extension in videoExtensions
        return when {
            marker != null && ("series" in folders || isVod) -> episode(entry, marker, extension)
            isVod -> M3uItem.Movie(movie(entry, extension), entry.group)
            else -> M3uItem.Live(channel(entry), entry.group)
        }
    }

    private fun channel(entry: M3uEntry) =
        RemoteChannel(
            remoteId = entry.url.stableKey(),
            name = entry.title,
            number = entry.tvgChannelNumber,
            logoUrl = entry.tvgLogo,
            categoryRemoteId = entry.group,
            epgChannelId = entry.tvgId,
            streamUrl = entry.url,
            containerExtension = null,
        )

    private fun movie(entry: M3uEntry, extension: String) =
        RemoteMovie(
            remoteId = entry.url.stableKey(),
            name = entry.title,
            categoryRemoteId = entry.group,
            posterUrl = entry.tvgLogo,
            rating = null,
            year = null,
            addedAt = null,
            streamUrl = entry.url,
            containerExtension = extension.ifEmpty { null },
        )

    private fun episode(entry: M3uEntry, marker: MatchResult, extension: String): M3uItem.Episode {
        val seriesName =
            entry.title
                .substring(0, marker.range.first)
                .trim(*separators)
                .ifEmpty { entry.title }
        val series =
            RemoteSeries(
                remoteId = "${entry.group.orEmpty()}|$seriesName".stableKey(),
                name = seriesName,
                categoryRemoteId = entry.group,
                posterUrl = entry.tvgLogo,
                rating = null,
                year = null,
                lastModifiedAt = null,
            )
        val episode =
            RemoteEpisode(
                remoteId = entry.url.stableKey(),
                season = marker.groupValues[1].toInt(),
                number = marker.groupValues[2].toInt(),
                title = entry.title,
                durationSeconds = null,
                plot = null,
                streamUrl = entry.url,
                containerExtension = extension.ifEmpty { null },
            )
        return M3uItem.Episode(series, episode, entry.group)
    }
}

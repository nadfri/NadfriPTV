package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Player data in memory. Stream links are `http://stream.test/<type>/<id or url>`; [noConnection]
 * makes them null. Saved positions also go to [titles], as the database would.
 */
class FakePlayerRepository(private val titles: FakeTitleRepository = FakeTitleRepository()) : PlayerRepository {
    override val preferences = MutableStateFlow(UserPreferences(activePlaylistId = 1))
    override val display = MutableStateFlow(PlayerDisplay())
    val channels = MutableStateFlow<List<Channel>>(emptyList())
    val speeds = mutableMapOf<String, Float>()
    val tracks = mutableMapOf<String, TrackChoice>()
    val saved = mutableListOf<PlaybackPosition>()
    var noConnection = false

    override suspend fun channel(id: Long) = channels.value.firstOrNull { it.id == id }

    override suspend fun streamUrl(playlistId: Long, type: ContentType, stream: StreamLocator): String? {
        if (noConnection) return null
        val tail =
            when (stream) {
                is StreamLocator.Xtream -> stream.streamId
                is StreamLocator.Direct -> stream.url
            }
        return "http://stream.test/${type.name.lowercase()}/$tail"
    }

    override suspend fun savePosition(position: PlaybackPosition) {
        saved += position
        titles.positions.value =
            titles.positions.value.filterNot {
                it.contentType == position.contentType && it.contentId == position.contentId
            } + position
    }

    override suspend fun speed(key: String) = speeds[key]

    override suspend fun setSpeed(key: String, speed: Float) {
        speeds[key] = speed
    }

    override suspend fun tracks(key: String) = tracks[key]

    override suspend fun setTracks(key: String, tracks: TrackChoice) {
        this.tracks[key] = tracks
    }

    override suspend fun setAspect(aspect: AspectFormat) {
        display.value = display.value.copy(aspect = aspect)
    }

    override suspend fun setSubtitleSize(size: SubtitleSize) {
        display.value = display.value.copy(subtitleSize = size)
    }

    override suspend fun setDefaultPlayer(packageName: String?, label: String?) {
        preferences.value =
            preferences.value.copy(
                defaultPlayerPackage = packageName,
                defaultPlayerLabel = label.takeIf { packageName != null },
            )
    }
}

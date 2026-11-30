package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.datastore.PlaybackSettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * What the player screen reads and writes besides the titles: the link to play, the position, and
 * what the player remembers (speed and tracks per content, display, default player). An interface
 * so the player is tested with a fake.
 */
interface PlayerRepository {
    val preferences: Flow<UserPreferences>

    val display: Flow<PlayerDisplay>

    suspend fun channel(id: Long): Channel?

    /** Null when the playlist has no usable connection any more. */
    suspend fun streamUrl(playlistId: Long, type: ContentType, stream: StreamLocator): String?

    suspend fun savePosition(position: PlaybackPosition)

    suspend fun speed(key: String): Float?

    suspend fun setSpeed(key: String, speed: Float)

    suspend fun tracks(key: String): TrackChoice?

    suspend fun setTracks(key: String, tracks: TrackChoice)

    suspend fun setAspect(aspect: AspectFormat)

    suspend fun setSubtitleSize(size: SubtitleSize)

    /** The player used without asking, and its name; null is the built-in one. */
    suspend fun setDefaultPlayer(packageName: String?, label: String? = null)
}

internal class DefaultPlayerRepository
    @Inject
    constructor(
        private val userPreferences: UserPreferencesDataSource,
        private val settings: PlaybackSettingsDataSource,
        private val playback: PlaybackRepository,
        private val channels: ChannelDao,
    ) : PlayerRepository {
        override val preferences = userPreferences.preferences

        override val display = settings.display

        override suspend fun channel(id: Long) = channels.get(id)?.toModel()

        override suspend fun streamUrl(playlistId: Long, type: ContentType, stream: StreamLocator) =
            playback.streamUrl(playlistId, type, stream)

        override suspend fun savePosition(position: PlaybackPosition) = playback.savePosition(position)

        override suspend fun speed(key: String) = settings.speed(key)

        override suspend fun setSpeed(key: String, speed: Float) = settings.setSpeed(key, speed)

        override suspend fun tracks(key: String) = settings.tracks(key)

        override suspend fun setTracks(key: String, tracks: TrackChoice) = settings.setTracks(key, tracks)

        override suspend fun setAspect(aspect: AspectFormat) = settings.setAspect(aspect)

        override suspend fun setSubtitleSize(size: SubtitleSize) = settings.setSubtitleSize(size)

        override suspend fun setDefaultPlayer(packageName: String?, label: String?) =
            userPreferences.update {
                it.copy(defaultPlayerPackage = packageName, defaultPlayerLabel = label.takeIf { packageName != null })
            }
    }

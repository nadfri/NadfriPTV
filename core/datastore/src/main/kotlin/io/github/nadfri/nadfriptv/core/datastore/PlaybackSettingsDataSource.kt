package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * What the built-in player remembers from one session to the next: the speed and the tracks per
 * content ([key] is chosen by the caller, e.g. `series_12`), and the display options.
 */
class PlaybackSettingsDataSource(private val dataStore: DataStore<Preferences>) {
    val display: Flow<PlayerDisplay> =
        dataStore.data.map { stored ->
            PlayerDisplay(
                aspect = enumOrNull<AspectFormat>(stored[aspectKey]) ?: AspectFormat.FIT,
                subtitleSize = enumOrNull<SubtitleSize>(stored[subtitleSizeKey]) ?: SubtitleSize.MEDIUM,
            )
        }

    suspend fun setAspect(aspect: AspectFormat) {
        dataStore.edit { it[aspectKey] = aspect.name }
    }

    suspend fun setSubtitleSize(size: SubtitleSize) {
        dataStore.edit { it[subtitleSizeKey] = size.name }
    }

    suspend fun speed(key: String): Float? = dataStore.data.first()[speedKey(key)]

    suspend fun setSpeed(key: String, speed: Float) {
        dataStore.edit { it[speedKey(key)] = speed }
    }

    suspend fun tracks(key: String): TrackChoice? {
        val stored = dataStore.data.first()
        if (stored[subtitlesOffKey(key)] == null) return null
        return TrackChoice(
            audioLanguage = stored[audioKey(key)],
            subtitleLanguage = stored[subtitleKey(key)],
            subtitlesOff = stored[subtitlesOffKey(key)] == true,
        )
    }

    suspend fun setTracks(key: String, tracks: TrackChoice) {
        dataStore.edit { stored ->
            stored.setOrRemove(audioKey(key), tracks.audioLanguage)
            stored.setOrRemove(subtitleKey(key), tracks.subtitleLanguage)
            stored[subtitlesOffKey(key)] = tracks.subtitlesOff
        }
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        enumValues<E>().firstOrNull { it.name == name }

    private companion object {
        val aspectKey = stringPreferencesKey("aspect")
        val subtitleSizeKey = stringPreferencesKey("subtitle_size")

        fun speedKey(key: String) = floatPreferencesKey("speed_$key")

        fun audioKey(key: String) = stringPreferencesKey("audio_$key")

        fun subtitleKey(key: String) = stringPreferencesKey("subtitles_$key")

        /** Always written with the tracks: its presence tells that the user chose them. */
        fun subtitlesOffKey(key: String) = booleanPreferencesKey("subtitles_off_$key")
    }
}

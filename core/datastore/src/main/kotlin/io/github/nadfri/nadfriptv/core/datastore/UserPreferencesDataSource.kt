package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.UpdateFrequency
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import io.github.nadfri.nadfriptv.core.model.VodSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** User settings stored with DataStore. Unknown or corrupted values fall back to the defaults. */
class UserPreferencesDataSource(private val dataStore: DataStore<Preferences>) {
    val preferences: Flow<UserPreferences> = dataStore.data.map { it.toUserPreferences() }

    /** Changes the settings atomically: `update { it.copy(highContrast = true) }`. */
    suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        dataStore.edit { stored -> stored.write(transform(stored.toUserPreferences())) }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            appLanguage = this[Keys.appLanguage],
            catalogUpdate = enumOrNull<UpdateFrequency>(this[Keys.catalogUpdate]) ?: defaults.catalogUpdate,
            guideUpdate = enumOrNull<UpdateFrequency>(this[Keys.guideUpdate]) ?: defaults.guideUpdate,
            notifyNewEpisodes = this[Keys.notifyNewEpisodes] ?: defaults.notifyNewEpisodes,
            preferredQuality = enumOrNull<Quality>(this[Keys.preferredQuality]) ?: defaults.preferredQuality,
            defaultPlayerPackage = this[Keys.defaultPlayerPackage],
            defaultPlayerLabel = this[Keys.defaultPlayerLabel],
            themeName = this[Keys.themeName],
            customAccentArgb = this[Keys.customAccentArgb],
            highContrast = this[Keys.highContrast] ?: defaults.highContrast,
            reducedMotion = this[Keys.reducedMotion] ?: defaults.reducedMotion,
            activePlaylistId = this[Keys.activePlaylistId],
            movieSort = enumOrNull<VodSort>(this[Keys.movieSort]) ?: defaults.movieSort,
            seriesSort = enumOrNull<VodSort>(this[Keys.seriesSort]) ?: defaults.seriesSort,
            searchLanguages = this[Keys.searchLanguages],
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(value: UserPreferences) {
        set(Keys.appLanguage, value.appLanguage)
        this[Keys.catalogUpdate] = value.catalogUpdate.name
        this[Keys.guideUpdate] = value.guideUpdate.name
        this[Keys.notifyNewEpisodes] = value.notifyNewEpisodes
        this[Keys.preferredQuality] = value.preferredQuality.name
        set(Keys.defaultPlayerPackage, value.defaultPlayerPackage)
        set(Keys.defaultPlayerLabel, value.defaultPlayerLabel)
        set(Keys.themeName, value.themeName)
        set(Keys.customAccentArgb, value.customAccentArgb)
        this[Keys.highContrast] = value.highContrast
        this[Keys.reducedMotion] = value.reducedMotion
        set(Keys.activePlaylistId, value.activePlaylistId)
        this[Keys.movieSort] = value.movieSort.name
        this[Keys.seriesSort] = value.seriesSort.name
        set(Keys.searchLanguages, value.searchLanguages)
    }

    /** Writes [value], or removes the key when it is null. */
    private fun <T> androidx.datastore.preferences.core.MutablePreferences.set(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        enumValues<E>().firstOrNull { it.name == name }

    private object Keys {
        val appLanguage = stringPreferencesKey("app_language")
        val catalogUpdate = stringPreferencesKey("catalog_update")
        val guideUpdate = stringPreferencesKey("guide_update")
        val notifyNewEpisodes = booleanPreferencesKey("notify_new_episodes")
        val preferredQuality = stringPreferencesKey("preferred_quality")
        val defaultPlayerPackage = stringPreferencesKey("default_player_package")
        val defaultPlayerLabel = stringPreferencesKey("default_player_label")
        val themeName = stringPreferencesKey("theme_name")
        val customAccentArgb = longPreferencesKey("custom_accent_argb")
        val highContrast = booleanPreferencesKey("high_contrast")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val activePlaylistId = longPreferencesKey("active_playlist_id")
        val movieSort = stringPreferencesKey("movie_sort")
        val seriesSort = stringPreferencesKey("series_sort")
        val searchLanguages = stringSetPreferencesKey("search_languages")
    }
}

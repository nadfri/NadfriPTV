package io.github.nadfri.nadfriptv.core.datastore

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.UpdateFrequency
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.source() = UserPreferencesDataSource(folder.preferencesStore(backgroundScope, "prefs"))

    @Test
    fun `a fresh install uses the defaults of the spec`() =
        runTest {
            val preferences = source().preferences.first()

            assertThat(preferences).isEqualTo(UserPreferences())
            assertThat(preferences.catalogUpdate).isEqualTo(UpdateFrequency.DAILY)
            assertThat(preferences.notifyNewEpisodes).isTrue()
        }

    @Test
    fun `changes are stored and nullable values can be cleared`() =
        runTest {
            val source = source()

            source.update {
                it.copy(preferredQuality = Quality.UHD, defaultPlayerPackage = "org.videolan.vlc", activePlaylistId = 3)
            }
            source.update { it.copy(defaultPlayerPackage = null, catalogUpdate = UpdateFrequency.WEEKLY) }

            val stored = source.preferences.first()
            assertThat(stored.preferredQuality).isEqualTo(Quality.UHD)
            assertThat(stored.defaultPlayerPackage).isNull()
            assertThat(stored.catalogUpdate).isEqualTo(UpdateFrequency.WEEKLY)
            assertThat(stored.activePlaylistId).isEqualTo(3)
        }
}

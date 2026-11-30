package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/** Only the session matters to the screens beyond Home, Live and Guide. */
class FakeBrowseRepository : BrowseRepository {
    override val session = MutableStateFlow<BrowseSession?>(null)

    fun signIn(playlistId: Long = PLAYLIST_ID, preferences: UserPreferences = UserPreferences()) {
        session.value = BrowseSession(Playlist(playlistId, "Maison", PlaylistKind.XTREAM, lastSyncAt = 1), preferences)
    }

    override fun home(playlistId: Long, rowSize: Int): Flow<HomeContent> = flowOf(HomeContent())

    override fun liveCategories(playlistId: Long): Flow<List<Category>> = flowOf(emptyList())

    override fun liveCategorySettings(playlistId: Long): Flow<CategorySettings> = flowOf(CategorySettings())

    override fun channels(playlistId: Long, categoryRemoteIds: List<String>): Flow<List<Channel>> = flowOf(emptyList())

    override fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>> =
        flowOf(emptyList())

    companion object {
        const val PLAYLIST_ID = 1L
    }
}

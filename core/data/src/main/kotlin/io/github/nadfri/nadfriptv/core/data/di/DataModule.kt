package io.github.nadfri.nadfriptv.core.data.di

import android.content.Context
import androidx.core.net.toUri
import androidx.work.WorkManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.CheckedPlaylistConnector
import io.github.nadfri.nadfriptv.core.data.repository.DefaultPlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistConnector
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomBrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomFavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomNewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomPlaylistRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomSearchRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomTitleRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomVodRepository
import io.github.nadfri.nadfriptv.core.data.repository.SearchRepository
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.data.sync.PlaylistFileOpener
import io.github.nadfri.nadfriptv.core.data.work.AutomaticSyncStarter
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncScheduler
import io.github.nadfri.nadfriptv.core.data.work.GuideRefresher
import io.github.nadfri.nadfriptv.core.data.work.WorkManagerSyncController
import kotlinx.coroutines.Dispatchers
import java.io.FileNotFoundException
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    /** The only place where real dispatchers are named; everything else receives them. */
    @Provides
    @Singleton
    fun dispatchers() = AppDispatchers(io = Dispatchers.IO, default = Dispatchers.Default)

    @Provides
    fun clock() = Clock { System.currentTimeMillis() }

    @Provides
    fun fileOpener(
        @ApplicationContext context: Context,
    ) =
        PlaylistFileOpener { uri ->
            try {
                context.contentResolver.openInputStream(uri.toUri())
                    ?: throw FileNotFoundException("Playlist file not found")
            } catch (e: SecurityException) {
                // The permission to read the picked file was revoked.
                throw FileNotFoundException("Playlist file no longer readable").apply { initCause(e) }
            }
        }

    @Provides
    @Singleton
    fun workManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions") // One binding per repository: nothing to split.
internal interface DataBindings {
    @Binds
    fun syncController(impl: WorkManagerSyncController): CatalogSyncController

    @Binds
    fun syncScheduler(impl: WorkManagerSyncController): CatalogSyncScheduler

    @Binds
    fun guideRefresher(impl: WorkManagerSyncController): GuideRefresher

    @Binds
    fun automaticSync(impl: WorkManagerSyncController): AutomaticSyncStarter

    @Binds
    fun connector(impl: CheckedPlaylistConnector): PlaylistConnector

    @Binds
    fun playlists(impl: RoomPlaylistRepository): PlaylistRepository

    @Binds
    fun browse(impl: RoomBrowseRepository): BrowseRepository

    @Binds
    fun vod(impl: RoomVodRepository): VodRepository

    @Binds
    fun titles(impl: RoomTitleRepository): TitleRepository

    @Binds
    fun favorites(impl: RoomFavoritesRepository): FavoritesRepository

    @Binds
    fun search(impl: RoomSearchRepository): SearchRepository

    @Binds
    fun player(impl: DefaultPlayerRepository): PlayerRepository
}

/** What changed in the catalogue since the user last looked: new episodes, new titles. */
@Module
@InstallIn(SingletonComponent::class)
internal interface CatalogNewsBindings {
    @Binds
    fun newEpisodes(impl: RoomNewEpisodesRepository): NewEpisodesRepository

    @Binds
    fun newTitles(impl: RoomNewTitlesRepository): NewTitlesRepository
}

package io.github.nadfri.nadfriptv.core.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import io.github.nadfri.nadfriptv.core.database.dao.CategoryDao
import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.database.dao.EpgDao
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.FavoriteDao
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.NewEpisodesDao
import io.github.nadfri.nadfriptv.core.database.dao.NewTitleDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaybackPositionDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaylistDao
import io.github.nadfri.nadfriptv.core.database.dao.SearchDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.database.entity.CategoryEntity
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.ChannelFtsEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpgProgramEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieDetailsEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieFtsEntity
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import io.github.nadfri.nadfriptv.core.database.entity.NewTitleEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesDetailsEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesFtsEntity

/** The local catalogue: the single source of truth the UI reads, filled by the sync. */
@Database(
    entities = [
        PlaylistEntity::class, CategoryEntity::class, ChannelEntity::class, MovieEntity::class,
        SeriesEntity::class, EpisodeEntity::class, PlaybackPositionEntity::class,
        ChannelFtsEntity::class, MovieFtsEntity::class, SeriesFtsEntity::class, EpgProgramEntity::class,
        FavoriteEntity::class, MovieDetailsEntity::class, SeriesDetailsEntity::class, NewEpisodesEntity::class,
        NewTitleEntity::class,
    ],
    version = 9,
    exportSchema = true,
    autoMigrations = [
        // 2: TV guide table, sort indexes for the home rows (newest series, top rated).
        AutoMigration(from = 1, to = 2),
        // 3: favourites, A → Z sort key and one index per sort of the category grids.
        AutoMigration(from = 2, to = 3, spec = FillSortNames::class),
        // 4: a still per episode.
        AutoMigration(from = 3, to = 4),
        // 5: the sheets of the titles opened, shown at once the next time.
        AutoMigration(from = 4, to = 5),
        // 6: the new episodes of the followed series.
        AutoMigration(from = 5, to = 6),
        // 7: the films and series that appeared in an update, for « Nouveau ».
        AutoMigration(from = 6, to = 7),
        // 8: when the channels, the films or the series alone were last updated.
        AutoMigration(from = 7, to = 8),
        // 9: the trailer of a series, like the one of a movie.
        AutoMigration(from = 8, to = 9),
    ],
)
@Suppress("TooManyFunctions") // One DAO per group of tables, as Room wants them.
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao

    abstract fun categoryDao(): CategoryDao

    abstract fun channelDao(): ChannelDao

    abstract fun movieDao(): MovieDao

    abstract fun seriesDao(): SeriesDao

    abstract fun episodeDao(): EpisodeDao

    abstract fun playbackPositionDao(): PlaybackPositionDao

    abstract fun epgDao(): EpgDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun newEpisodesDao(): NewEpisodesDao

    abstract fun newTitleDao(): NewTitleDao

    abstract fun searchDao(): SearchDao

    companion object {
        const val FILE_NAME = "catalog.db"

        /** [name] null gives an in-memory database (tests). */
        fun create(context: Context, name: String? = FILE_NAME): CatalogDatabase {
            val builder =
                if (name == null) {
                    Room.inMemoryDatabaseBuilder(context, CatalogDatabase::class.java)
                } else {
                    Room.databaseBuilder(context, CatalogDatabase::class.java, name)
                }
            return builder.build()
        }
    }
}

/** Runs writes atomically without exposing Room to the modules above. */
interface TransactionRunner {
    suspend fun <T> inTransaction(block: suspend () -> T): T
}

class RoomTransactionRunner(private val database: CatalogDatabase) : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = database.withTransaction { block() }
}

package io.github.nadfri.nadfriptv.core.database.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.database.CatalogDatabase
import io.github.nadfri.nadfriptv.core.database.RoomTransactionRunner
import io.github.nadfri.nadfriptv.core.database.TransactionRunner
import javax.inject.Singleton

/** One provider per DAO: the count grows with the tables, not with what the module does. */
@Suppress("TooManyFunctions")
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): CatalogDatabase = CatalogDatabase.create(context)

    @Provides
    fun transactionRunner(database: CatalogDatabase): TransactionRunner = RoomTransactionRunner(database)

    @Provides
    fun playlistDao(database: CatalogDatabase) = database.playlistDao()

    @Provides
    fun categoryDao(database: CatalogDatabase) = database.categoryDao()

    @Provides
    fun channelDao(database: CatalogDatabase) = database.channelDao()

    @Provides
    fun movieDao(database: CatalogDatabase) = database.movieDao()

    @Provides
    fun seriesDao(database: CatalogDatabase) = database.seriesDao()

    @Provides
    fun episodeDao(database: CatalogDatabase) = database.episodeDao()

    @Provides
    fun playbackPositionDao(database: CatalogDatabase) = database.playbackPositionDao()

    @Provides
    fun favoriteDao(database: CatalogDatabase) = database.favoriteDao()

    @Provides
    fun newEpisodesDao(database: CatalogDatabase) = database.newEpisodesDao()

    @Provides
    fun newTitleDao(database: CatalogDatabase) = database.newTitleDao()

    @Provides
    fun epgDao(database: CatalogDatabase) = database.epgDao()

    @Provides
    fun searchDao(database: CatalogDatabase) = database.searchDao()
}

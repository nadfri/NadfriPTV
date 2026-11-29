package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Updates an Xtream playlist: channels, movies and series are downloaded **in parallel**, decoded
 * as streams and written batch by batch, only where something changed. Detail sheets and episodes
 * are not part of it: they are loaded when the user opens a movie or a series.
 */
internal class XtreamCatalogSync
    @Inject
    constructor(
        private val client: XtreamClient,
        private val tables: CatalogTables,
    ) {
        suspend fun sync(playlistId: Long, connection: PlaylistConnection.Xtream): SyncReport =
            coroutineScope {
                val startedAt = System.nanoTime()
                client.authenticate(connection)
                val channels =
                    async {
                        syncType(
                            playlistId,
                            connection,
                            ContentType.LIVE,
                            tables.channels(playlistId),
                            client::liveStreams,
                        )
                    }
                val movies =
                    async {
                        syncType(
                            playlistId,
                            connection,
                            ContentType.MOVIE,
                            tables.movies(playlistId),
                            client::movies,
                        )
                    }
                val series =
                    async {
                        syncType(
                            playlistId,
                            connection,
                            ContentType.SERIES,
                            tables.series(playlistId),
                            client::series,
                        )
                    }
                SyncReport(channels.await(), movies.await(), series.await(), durationMs = elapsedMs(startedAt))
            }

        /** Episodes of one series, compared with those already known (new-episode badges rely on it). */
        suspend fun syncEpisodes(
            seriesId: Long,
            seriesRemoteId: String,
            connection: PlaylistConnection.Xtream,
        ): SyncCounts {
            val table = tables.episodesOfSeries(seriesId)
            table.start()
            table.write(client.seriesEpisodes(connection, seriesRemoteId).map { EpisodeRow(seriesId, it) })
            return table.finish()
        }

        private suspend fun <R : Any> syncType(
            playlistId: Long,
            connection: PlaylistConnection.Xtream,
            type: ContentType,
            table: TableSync<R, *>,
            items: (PlaylistConnection.Xtream) -> Flow<List<R>>,
        ): SyncCounts {
            val categories = tables.categories(playlistId, type)
            categories.start()
            categories.write(client.categories(connection, type).mapIndexed(::PositionedCategory))
            table.start()
            items(connection).collect { table.write(it) }
            categories.finish()
            return table.finish()
        }
    }

internal fun elapsedMs(startedAtNanos: Long) = (System.nanoTime() - startedAtNanos) / NANOS_PER_MILLI

private const val NANOS_PER_MILLI = 1_000_000L

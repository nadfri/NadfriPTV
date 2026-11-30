package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Updates an Xtream playlist: channels, movies and series are downloaded as streams and written
 * batch by batch, only where something changed. Detail sheets and episodes
 * are not part of it: they are loaded when the user opens a movie or a series.
 */
internal class XtreamCatalogSync
    @Inject
    constructor(
        private val client: XtreamClient,
        private val tables: CatalogTables,
    ) {
        /**
         * Channels first, then movies, then series, one after the other: live TV becomes usable within
         * seconds, and an old TV box never decodes three large lists at once.
         */
        suspend fun sync(
            playlistId: Long,
            connection: PlaylistConnection.Xtream,
            listener: SyncProgressListener = SyncProgressListener.None,
        ): SyncReport {
            val startedAt = System.nanoTime()
            client.authenticate(connection)
            val progress = ProgressTracker(listener)
            val channels =
                syncType(
                    playlistId,
                    connection,
                    ContentType.LIVE,
                    tables.channels(playlistId),
                    progress,
                    client::liveStreams,
                )
            val movies =
                syncType(playlistId, connection, ContentType.MOVIE, tables.movies(playlistId), progress, client::movies)
            val series =
                syncType(
                    playlistId,
                    connection,
                    ContentType.SERIES,
                    tables.series(playlistId),
                    progress,
                    client::series,
                )
            return SyncReport(channels, movies, series, durationMs = elapsedMs(startedAt))
        }

        /**
         * Episodes of one series, compared with those already known (new-episode badges rely on it), and
         * its detail sheet, which is not stored: it is read again each time the series is opened.
         */
        suspend fun syncEpisodes(
            seriesId: Long,
            seriesRemoteId: String,
            connection: PlaylistConnection.Xtream,
        ): EpisodesSync {
            val info = client.seriesInfo(connection, seriesRemoteId)
            val table = tables.episodesOfSeries(seriesId)
            table.start()
            table.write(info.episodes.map { EpisodeRow(seriesId, it) })
            return EpisodesSync(table.finish(), info.details)
        }

        private suspend fun <R : Any> syncType(
            playlistId: Long,
            connection: PlaylistConnection.Xtream,
            type: ContentType,
            table: TableSync<R, *>,
            progress: ProgressTracker,
            items: (PlaylistConnection.Xtream) -> Flow<List<R>>,
        ): SyncCounts {
            progress.update(type, TypeProgress.Running(0))
            val categories = tables.categories(playlistId, type)
            categories.start()
            categories.write(client.categories(connection, type).mapIndexed(::PositionedCategory))
            table.start()
            var read = 0
            items(connection).collect { batch ->
                table.write(batch)
                read += batch.size
                progress.update(type, TypeProgress.Running(read))
            }
            val categoryCounts = categories.finish()
            val counts = table.finish()
            progress.update(type, TypeProgress.Done(counts.total, categoryCounts.total))
            return counts
        }
    }

internal fun elapsedMs(startedAtNanos: Long) = (System.nanoTime() - startedAtNanos) / NANOS_PER_MILLI

private const val NANOS_PER_MILLI = 1_000_000L

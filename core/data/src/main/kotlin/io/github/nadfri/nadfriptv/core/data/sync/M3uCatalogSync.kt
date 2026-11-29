package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.network.RemoteCategory
import io.github.nadfri.nadfriptv.core.network.m3u.M3uItem
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Updates an M3U playlist from its entries, read as a stream. Series and their episodes come with
 * the list; categories are the `group-title`s, in order of first appearance.
 */
internal class M3uCatalogSync
    @Inject
    constructor(private val tables: CatalogTables) {
        /** The three types arrive mixed in one file, so they progress together. */
        suspend fun sync(
            playlistId: Long,
            entries: Flow<List<M3uItem>>,
            listener: SyncProgressListener = SyncProgressListener.None,
        ): SyncReport {
            val startedAt = System.nanoTime()
            val progress = ProgressTracker(listener)
            val run = M3uRun(playlistId, tables)
            run.start()
            progress.update { running(run) }
            entries.collect {
                run.write(it)
                progress.update { running(run) }
            }
            val report = run.finish(durationMs = { elapsedMs(startedAt) })
            progress.update {
                SyncProgress(
                    live = TypeProgress.Done(report.channels.total, run.groupCount(ContentType.LIVE)),
                    movies = TypeProgress.Done(report.movies.total, run.groupCount(ContentType.MOVIE)),
                    series = TypeProgress.Done(report.series.total, run.groupCount(ContentType.SERIES)),
                )
            }
            return report
        }

        private fun running(run: M3uRun) =
            SyncProgress(
                live = TypeProgress.Running(run.read(ContentType.LIVE)),
                movies = TypeProgress.Running(run.read(ContentType.MOVIE)),
                series = TypeProgress.Running(run.read(ContentType.SERIES)),
            )
    }

private class M3uRun(private val playlistId: Long, private val tables: CatalogTables) {
    private val channels = tables.channels(playlistId)
    private val movies = tables.movies(playlistId)
    private val series = tables.series(playlistId)
    private val episodes = tables.episodes(playlistId)
    private val groups = ContentType.entries.associateWith { LinkedHashSet<String>() }
    private val read = ContentType.entries.associateWith { 0 }.toMutableMap()
    private val seriesSeen = HashSet<String>()

    fun read(type: ContentType): Int = read.getValue(type)

    fun groupCount(type: ContentType): Int = groups.getValue(type).size

    suspend fun start() {
        listOf(channels, movies, series, episodes).forEach { it.start() }
    }

    suspend fun write(batch: List<M3uItem>) {
        channels.write(batch.filterIsInstance<M3uItem.Live>().map { it.channel })
        movies.write(batch.filterIsInstance<M3uItem.Movie>().map { it.movie })
        val batchEpisodes = batch.filterIsInstance<M3uItem.Episode>()
        series.write(batchEpisodes.map { it.series })
        episodes.write(
            batchEpisodes.mapNotNull { item ->
                series.idOf(item.series.remoteId)?.let { EpisodeRow(it, item.episode) }
            },
        )
        batch.forEach { item -> item.group?.let { groups.getValue(item.type).add(it) } }
        read[ContentType.LIVE] = read.getValue(ContentType.LIVE) + batch.count { it is M3uItem.Live }
        read[ContentType.MOVIE] = read.getValue(ContentType.MOVIE) + batch.count { it is M3uItem.Movie }
        batchEpisodes.forEach { seriesSeen.add(it.series.remoteId) }
        read[ContentType.SERIES] = seriesSeen.size
    }

    suspend fun finish(durationMs: () -> Long): SyncReport {
        for ((type, names) in groups) {
            val categories = tables.categories(playlistId, type)
            categories.start()
            categories.write(names.mapIndexed { index, name -> PositionedCategory(index, RemoteCategory(name, name)) })
            categories.finish()
        }
        val episodeCounts = episodes.finish()
        return SyncReport(channels.finish(), movies.finish(), series.finish(), episodeCounts, durationMs())
    }

    private val M3uItem.type
        get() =
            when (this) {
                is M3uItem.Live -> ContentType.LIVE
                is M3uItem.Movie -> ContentType.MOVIE
                is M3uItem.Episode -> ContentType.SERIES
            }
}

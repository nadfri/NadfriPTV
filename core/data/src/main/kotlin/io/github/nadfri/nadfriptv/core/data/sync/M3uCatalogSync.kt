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
        suspend fun sync(playlistId: Long, entries: Flow<List<M3uItem>>): SyncReport {
            val startedAt = System.nanoTime()
            val run = M3uRun(playlistId, tables)
            run.start()
            entries.collect { run.write(it) }
            return run.finish(durationMs = { elapsedMs(startedAt) })
        }
    }

private class M3uRun(private val playlistId: Long, private val tables: CatalogTables) {
    private val channels = tables.channels(playlistId)
    private val movies = tables.movies(playlistId)
    private val series = tables.series(playlistId)
    private val episodes = tables.episodes(playlistId)
    private val groups = ContentType.entries.associateWith { LinkedHashSet<String>() }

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

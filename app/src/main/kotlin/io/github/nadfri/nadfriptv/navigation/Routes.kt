package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.model.SearchTab
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import kotlinx.serialization.Serializable

/** Typed routes of the app. Features never see each other: only :app knows them all. */
@Serializable
data object ConnectionRoute : NavKey

@Serializable
data class SyncRoute(val playlistId: Long) : NavKey

@Serializable
data object HomeRoute : NavKey

/** « Voir tout » of a Home row: every title in the row's [ranking], on the row's [type], with the rail on Home. */
@Serializable
data class SeeAllRoute(val ranking: TitleRanking, val type: ContentType = ContentType.MOVIE) : NavKey

@Serializable
data object LiveRoute : NavKey

@Serializable
data class LivePlayerRoute(val channelId: Long) : NavKey

@Serializable
data object GuideRoute : NavKey

@Serializable
data object MoviesRoute : NavKey

@Serializable
data object SeriesRoute : NavKey

@Serializable
data object MyListRoute : NavKey

@Serializable
data class MovieSheetRoute(val movieId: Long) : NavKey

@Serializable
data class SeriesSheetRoute(val seriesId: Long) : NavKey

internal val NavKey.isVodSheet: Boolean
    get() = this is MovieSheetRoute || this is SeriesSheetRoute

/** The player, full screen: a movie, an episode of [seriesId], or a live channel. */
@Serializable
data class PlayerRoute(
    val kind: PlayKind,
    val id: Long,
    val seriesId: Long = 0,
    val start: PlayStart = PlayStart.BEGINNING,
) : NavKey

@Serializable
enum class PlayKind { MOVIE, EPISODE, CHANNEL }

/**
 * Recherche, on [tab]: the rail's magnifier opens it on « Tout », the « Rechercher » row of a section on
 * that section's tab. It opens over the screen it came from, which Back finds as it was (SheetOver).
 */
@Serializable
data class SearchRoute(val tab: SearchTab = SearchTab.ALL) : NavKey

/** A rail tab not built yet. */
@Serializable
data class ComingSoonRoute(val place: Upcoming) : NavKey

/** Places still to build, with the tab that shows them ([MainTab]). */
@Serializable
enum class Upcoming { SETTINGS, }

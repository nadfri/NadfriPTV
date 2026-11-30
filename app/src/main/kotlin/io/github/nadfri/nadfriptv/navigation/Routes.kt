package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Typed routes of the app. Features never see each other: only :app knows them all. */
@Serializable
data object ConnectionRoute : NavKey

@Serializable
data class SyncRoute(val playlistId: Long) : NavKey

@Serializable
data object HomeRoute : NavKey

@Serializable
data object LiveRoute : NavKey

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

/** A place not built yet: a rail tab, or what a card opens (sheet, player). */
@Serializable
data class ComingSoonRoute(val place: Upcoming) : NavKey

/** Places still to build, with the tab that shows them ([MainTab]) when they have one. */
@Serializable
enum class Upcoming { SEARCH, SETTINGS, PLAYER }

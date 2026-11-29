package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Typed routes of the app. Features never see each other: only :app knows them all. */
@Serializable
data object ConnectionRoute : NavKey

@Serializable
data class SyncRoute(val playlistId: Long) : NavKey

/** Placeholder until the Home screen (plan step 6). */
@Serializable
data object HomeRoute : NavKey

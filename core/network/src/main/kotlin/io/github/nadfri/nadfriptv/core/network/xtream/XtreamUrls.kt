package io.github.nadfri.nadfriptv.core.network.xtream

import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Builds every Xtream URL. Credentials are added as encoded query parameters or path segments. */
object XtreamUrls {
    private val endpointFiles = setOf("player_api.php", "get.php", "xmltv.php", "panel_api.php")

    /**
     * Turns what the user typed (`host:8080`, `http://host/`, a pasted `player_api.php?...` link) into
     * the server root, or throws [CatalogException.InvalidAddress].
     */
    fun serverRoot(raw: String): HttpUrl {
        val trimmed = raw.trim()
        val withScheme = if ("://" in trimmed) trimmed else "http://$trimmed"
        val url = withScheme.toHttpUrlOrNull() ?: throw CatalogException.InvalidAddress()
        val segments = url.pathSegments.filter { it.isNotEmpty() }.toMutableList()
        if (segments.lastOrNull()?.lowercase() in endpointFiles) segments.removeAt(segments.lastIndex)
        val builder =
            url
                .newBuilder()
                .query(null)
                .fragment(null)
                .encodedPath("/")
        segments.forEach { builder.addPathSegment(it) }
        return builder.build()
    }

    fun api(
        connection: PlaylistConnection.Xtream,
        action: String? = null,
        vararg params: Pair<String, String>,
    ): HttpUrl {
        val builder =
            serverRoot(connection.serverUrl)
                .newBuilder()
                .addPathSegment("player_api.php")
                .addQueryParameter("username", connection.username)
                .addQueryParameter("password", connection.password)
        action?.let { builder.addQueryParameter("action", it) }
        params.forEach { (name, value) -> builder.addQueryParameter(name, value) }
        return builder.build()
    }

    fun xmltv(connection: PlaylistConnection.Xtream): HttpUrl =
        serverRoot(connection.serverUrl)
            .newBuilder()
            .addPathSegment("xmltv.php")
            .addQueryParameter("username", connection.username)
            .addQueryParameter("password", connection.password)
            .build()

    /** Link to play a stream: `/live/`, `/movie/` or `/series/` + user + password + `id.extension`. */
    fun stream(
        connection: PlaylistConnection.Xtream,
        type: ContentType,
        streamId: String,
        containerExtension: String?,
    ): String {
        val (folder, defaultExtension) =
            when (type) {
                ContentType.LIVE -> "live" to "ts"
                ContentType.MOVIE -> "movie" to "mp4"
                ContentType.SERIES -> "series" to "mp4"
            }
        return serverRoot(connection.serverUrl)
            .newBuilder()
            .addPathSegment(folder)
            .addPathSegment(connection.username)
            .addPathSegment(connection.password)
            .addPathSegment("$streamId.${containerExtension ?: defaultExtension}")
            .build()
            .toString()
    }
}

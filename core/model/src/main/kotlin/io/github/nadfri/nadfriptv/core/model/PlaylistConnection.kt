package io.github.nadfri.nadfriptv.core.model

/**
 * How to reach a playlist. Every variant may carry secrets (an M3U link usually embeds the user name
 * and password), so [toString] never prints them: they must not end up in logs or crash reports.
 */
sealed interface PlaylistConnection {
    val kind: PlaylistKind

    data class Xtream(val serverUrl: String, val username: String, val password: String) : PlaylistConnection {
        override val kind get() = PlaylistKind.XTREAM

        override fun toString() = "Xtream(server=<hidden>, username=<hidden>, password=<hidden>)"
    }

    data class M3uUrl(val url: String) : PlaylistConnection {
        override val kind get() = PlaylistKind.M3U_URL

        override fun toString() = "M3uUrl(url=<hidden>)"
    }

    /** A local file picked by the user, as a content URI. */
    data class M3uFile(val uri: String) : PlaylistConnection {
        override val kind get() = PlaylistKind.M3U_FILE

        override fun toString() = "M3uFile(uri=<hidden>)"
    }
}

package io.github.nadfri.nadfriptv.core.model

/**
 * Where to play a stream from. Xtream URLs are rebuilt at play time from the encrypted credentials,
 * so the database never stores them; M3U entries keep the link the playlist gave.
 */
sealed interface StreamLocator {
    data class Xtream(val streamId: String, val containerExtension: String?) : StreamLocator

    data class Direct(val url: String) : StreamLocator {
        override fun toString() = "Direct(url=<hidden>)"
    }
}

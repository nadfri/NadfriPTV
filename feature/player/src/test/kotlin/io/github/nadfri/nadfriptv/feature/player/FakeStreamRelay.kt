package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.player.external.StreamRelay

/** Hands out a recognisable local address and remembers what it relays. */
class FakeStreamRelay : StreamRelay {
    var relayed: String? = null
        private set

    override suspend fun open(url: String): String {
        relayed = url
        return LOCAL
    }

    override fun close() {
        relayed = null
    }

    companion object {
        const val LOCAL = "http://127.0.0.1:1234/token/stream"
    }
}

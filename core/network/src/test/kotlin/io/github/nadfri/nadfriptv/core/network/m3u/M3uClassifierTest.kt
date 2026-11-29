package io.github.nadfri.nadfriptv.core.network.m3u

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class M3uClassifierTest {
    private fun entry(title: String, url: String, group: String? = "Groupe") = M3uEntry(title, url, emptyMap(), group)

    @Test
    fun `live links become channels keyed by a stable hash of the link`() {
        val item = M3uClassifier.classify(entry("Info", "http://s.example.test/u/p/1.ts"))
        val again = M3uClassifier.classify(entry("Info renamed", "http://s.example.test/u/p/1.ts"))

        assertThat(item).isInstanceOf(M3uItem.Live::class.java)
        val channel = (item as M3uItem.Live).channel
        assertThat(channel.streamUrl).isEqualTo("http://s.example.test/u/p/1.ts")
        assertThat(channel.categoryRemoteId).isEqualTo("Groupe")
        assertThat((again as M3uItem.Live).channel.remoteId).isEqualTo(channel.remoteId)
    }

    @Test
    fun `movie folders and video files become movies`() {
        val fromFolder = M3uClassifier.classify(entry("Film", "http://s.example.test/movie/u/p/2.mkv"))
        val fromExtension = M3uClassifier.classify(entry("Film", "http://s.example.test/vod/2.mp4?token=x"))

        assertThat((fromFolder as M3uItem.Movie).movie.containerExtension).isEqualTo("mkv")
        assertThat(fromExtension).isInstanceOf(M3uItem.Movie::class.java)
    }

    @Test
    fun `episode markers group episodes under one series`() {
        val first = M3uClassifier.classify(entry("La Série S01 E02", "http://s.example.test/series/u/p/3.mp4"))
        val second = M3uClassifier.classify(entry("La Série - S1E3", "http://s.example.test/series/u/p/4.mp4"))

        first as M3uItem.Episode
        second as M3uItem.Episode
        assertThat(first.series.name).isEqualTo("La Série")
        assertThat(first.series.remoteId).isEqualTo(second.series.remoteId)
        assertThat(listOf(first.episode.season, first.episode.number)).containsExactly(1, 2).inOrder()
        assertThat(listOf(second.episode.season, second.episode.number)).containsExactly(1, 3).inOrder()
    }

    @Test
    fun `a live channel whose name looks like an episode stays live`() {
        val item = M3uClassifier.classify(entry("Canal S01E02", "http://s.example.test/live/u/p/5.ts"))

        assertThat(item).isInstanceOf(M3uItem.Live::class.java)
    }
}

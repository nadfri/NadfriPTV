package io.github.nadfri.nadfriptv.core.player.external

import android.app.Activity
import android.content.Intent
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExternalPlayersTest {
    private val vlc = ExternalPlayerApp(ExternalPlayers.VLC, "VLC")
    private val mx = ExternalPlayerApp(ExternalPlayers.MX_FREE, "MX Player")
    private val mxPro = ExternalPlayerApp(ExternalPlayers.MX_PRO, "MX Player Pro")
    private val other = ExternalPlayerApp("com.example.player", "Lecteur")
    private val url = "http://example.test/movie/u/p/1.mkv"

    @Test
    fun `the empty stub Android TV answers with is not a player`() {
        assertThat(ExternalPlayers.isPlayer("com.android.tv.frameworkpackagestubs")).isFalse()
        assertThat(ExternalPlayers.isPlayer(ExternalPlayers.VLC)).isTrue()
    }

    @Test
    fun `VLC is opened on its player screen first, which hands the position back`() {
        val (byActivity, byPackage) = ExternalPlayers.intents(vlc, url, "Film", 0)
        assertThat(byActivity.component?.className).isEqualTo("org.videolan.vlc.gui.video.VideoPlayerActivity")
        assertThat(byPackage.component).isNull()
        assertThat(byPackage.`package`).isEqualTo("org.videolan.vlc")
    }

    @Test
    fun `VLC opens in a task of its own and is not asked for a result`() {
        // Asked for a result inside NadfriPTV's task, VLC's TV interface reopens itself elsewhere
        // and stops at once (seen on Android TV 14 with VLC 3.7).
        ExternalPlayers.intents(vlc, url, "Film", 0).forEach { intent ->
            assertThat(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK).isNotEqualTo(0)
        }
        assertThat(ExternalPlayers.handsBackResult(vlc)).isFalse()
        assertThat(ExternalPlayers.handsBackResult(mx)).isTrue()
        assertThat(ExternalPlayers.handsBackResult(other)).isTrue()
        assertThat(ExternalPlayers.returnsPosition(vlc)).isFalse()
        assertThat(ExternalPlayers.returnsPosition(mx)).isTrue()
        assertThat(ExternalPlayers.returnsPosition(other)).isFalse()
    }

    @Test
    fun `VLC starts at the position, as a long in milliseconds`() {
        val intent = ExternalPlayers.intents(vlc, url, "Ligne de fuite", 2_832_000).first()
        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.`package`).isEqualTo("org.videolan.vlc")
        assertThat(intent.dataString).isEqualTo(url)
        assertThat(intent.getLongExtra("position", -1)).isEqualTo(2_832_000)
        assertThat(intent.getBooleanExtra("from_start", true)).isFalse()
        assertThat(intent.getStringExtra("title")).isEqualTo("Ligne de fuite")
    }

    @Test
    fun `VLC from the beginning says so`() {
        val intent = ExternalPlayers.intents(vlc, url, "Film", 0).first()
        assertThat(intent.getBooleanExtra("from_start", false)).isTrue()
    }

    @Test
    fun `MX Player is opened by activity name, asks for a result and gets an int position`() {
        val (byActivity, byPackage) = ExternalPlayers.intents(mx, url, "Film", 60_000)
        assertThat(byActivity.component?.className).isEqualTo("com.mxtech.videoplayer.ad.ActivityScreen")
        assertThat(byActivity.getBooleanExtra("return_result", false)).isTrue()
        assertThat(byActivity.getIntExtra("position", -1)).isEqualTo(60_000)
        assertThat(byPackage.component).isNull()
        assertThat(byPackage.`package`).isEqualTo("com.mxtech.videoplayer.ad")
        val pro = ExternalPlayers.intents(mxPro, url, "Film", 0).first()
        assertThat(pro.component?.className).isEqualTo("com.mxtech.videoplayer.ActivityScreen")
        assertThat(pro.hasExtra("position")).isFalse()
    }

    @Test
    fun `VLC returns its position and duration`() {
        val data = Intent().putExtra("extra_position", 3_000_000L).putExtra("extra_duration", 7_443_000L)
        assertThat(ExternalPlayers.result(vlc, Activity.RESULT_OK, data))
            .isEqualTo(ExternalResult.Reported(3_000_000, 7_443_000))
        assertThat(ExternalPlayers.result(vlc, 3, null)).isEqualTo(ExternalResult.Failed)
    }

    @Test
    fun `MX Player returns its position, or that it played to the end`() {
        val stopped = Intent().putExtra("position", 125_000).putExtra("duration", 600_000).putExtra("end_by", "user")
        assertThat(ExternalPlayers.result(mx, Activity.RESULT_OK, stopped))
            .isEqualTo(ExternalResult.Reported(125_000, 600_000))
        val ended = Intent().putExtra("end_by", "playback_completion")
        assertThat(ExternalPlayers.result(mx, Activity.RESULT_OK, ended)).isEqualTo(ExternalResult.Completed)
        assertThat(ExternalPlayers.result(mx, Activity.RESULT_CANCELED, null)).isEqualTo(ExternalResult.Failed)
    }

    @Test
    fun `other players get the usual position extra and are estimated whatever they return`() {
        assertThat(
            ExternalPlayers.intents(other, url, "Film", 5_000).single().getIntExtra("position", -1),
        ).isEqualTo(5_000)
        assertThat(ExternalPlayers.result(other, Activity.RESULT_CANCELED, null)).isEqualTo(ExternalResult.Unreported)
        assertThat(other.kind).isEqualTo(ExternalPlayerKind.OTHER)
    }
}

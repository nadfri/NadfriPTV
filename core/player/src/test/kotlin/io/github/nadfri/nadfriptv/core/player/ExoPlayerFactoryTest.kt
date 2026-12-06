package io.github.nadfri.nadfriptv.core.player

import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExoPlayerFactoryTest {
    @Test
    fun `the built-in player initializes before opening its first stream`() {
        val player = ExoPlayerFactory.create(ApplicationProvider.getApplicationContext(), object : Player.Listener {})
        try {
            assertThat(player.playbackState).isEqualTo(Player.STATE_IDLE)
        } finally {
            player.release()
        }
    }
}

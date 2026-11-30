package io.github.nadfri.nadfriptv.core.player

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerStatesTest {
    private fun refused(code: Int) =
        HttpDataSource.InvalidResponseCodeException(
            code,
            null,
            null,
            emptyMap(),
            DataSpec.Builder().setUri("http://stream.test/movie/1.mkv").build(),
            ByteArray(0),
        )

    @Test
    fun `the HTTP status of a refused stream is found in the causes`() {
        val error = PlaybackException("Source error", refused(503), PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        assertThat(PlayerStates.httpCodeOf(error)).isEqualTo(503)
    }

    @Test
    fun `a server that never answers has no HTTP status`() {
        val error =
            PlaybackException("Source error", IOException(), PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        assertThat(PlayerStates.httpCodeOf(error)).isNull()
    }
}

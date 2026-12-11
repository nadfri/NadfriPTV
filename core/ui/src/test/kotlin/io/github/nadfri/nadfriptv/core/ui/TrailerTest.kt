package io.github.nadfri.nadfriptv.core.ui

import android.app.Activity
import android.content.Intent
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class TrailerTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Test
    fun `the trailer opens as a web link, which YouTube on TV plays at once`() {
        // YouTube on Android TV takes « vnd.youtube:<id> » but only shows its home: the video never starts.
        Trailer.open(activity, "r1qYBuBrBWg")

        val started = shadowOf(activity).nextStartedActivity
        assertThat(started.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(started.dataString).isEqualTo("https://www.youtube.com/watch?v=r1qYBuBrBWg")
    }
}

package io.github.nadfri.nadfriptv.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/** Opens a trailer in YouTube, else in whatever reads web links; says so when nothing can. */
object Trailer {
    fun open(
        context: Context,
        youtubeId: String,
    ) {
        // The web link, not « vnd.youtube:<id> »: YouTube on Android TV takes that one but only shows its home.
        val intent = Intent(Intent.ACTION_VIEW, "https://www.youtube.com/watch?v=$youtubeId".toUri())
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.sheet_no_trailer_app, Toast.LENGTH_LONG).show()
        }
    }
}

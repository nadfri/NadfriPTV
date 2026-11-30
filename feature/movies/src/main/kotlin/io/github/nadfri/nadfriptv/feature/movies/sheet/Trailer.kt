package io.github.nadfri.nadfriptv.feature.movies.sheet

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import io.github.nadfri.nadfriptv.core.ui.R as CoreUiR

/** Opens a trailer in the YouTube app, else in whatever reads YouTube links; says so when nothing can. */
internal object Trailer {
    fun open(
        context: Context,
        youtubeId: String,
    ) {
        val opened =
            listOf("vnd.youtube:$youtubeId", "https://www.youtube.com/watch?v=$youtubeId").any { link ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            }
        if (!opened) Toast.makeText(context, CoreUiR.string.sheet_no_trailer_app, Toast.LENGTH_LONG).show()
    }
}

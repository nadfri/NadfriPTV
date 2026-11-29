package io.github.nadfri.nadfriptv.feature.onboarding.connection

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Opens the system file picker; many TV boxes have none, which [unavailable] reports. */
internal class PlaylistFilePicker(
    val pick: () -> Unit,
    val unavailable: Boolean,
)

@Composable
internal fun rememberPlaylistFilePicker(onPicked: (uri: String, displayName: String?) -> Unit): PlaylistFilePicker {
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                keepReadAccess(context, uri)
                onPicked(uri.toString(), displayName(context, uri))
            }
        }
    val pick =
        remember(launcher) {
            {
                try {
                    // .m3u files have no reliable MIME type across devices: offer every file.
                    launcher.launch(arrayOf("*/*"))
                } catch (_: ActivityNotFoundException) {
                    unavailable = true
                }
            }
        }
    return remember(pick, unavailable) { PlaylistFilePicker(pick, unavailable) }
}

/** Later syncs read the file again, after a restart: keep the permission. */
private fun keepReadAccess(
    context: Context,
    uri: Uri,
) {
    try {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
        // The provider does not offer lasting access; the first sync still works.
    }
}

private fun displayName(
    context: Context,
    uri: Uri,
): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

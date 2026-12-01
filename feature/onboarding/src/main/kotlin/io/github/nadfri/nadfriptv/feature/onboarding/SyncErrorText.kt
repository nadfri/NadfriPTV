package io.github.nadfri.nadfriptv.feature.onboarding

import androidx.annotation.StringRes
import io.github.nadfri.nadfriptv.core.data.sync.SyncError

/** What to tell the user for each failure (plan step 5: wrong details, unreachable, expired…). */
@StringRes
internal fun SyncError.message(): Int =
    when (this) {
        SyncError.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        SyncError.ACCOUNT_EXPIRED -> R.string.error_account_expired
        SyncError.SERVER_UNREACHABLE -> R.string.error_server_unreachable
        SyncError.SERVER_ERROR -> R.string.error_server_error
        SyncError.INVALID_ADDRESS -> R.string.error_invalid_address
        SyncError.NOT_A_PLAYLIST -> R.string.error_not_a_playlist
        SyncError.FILE_UNREADABLE -> R.string.error_file_unreadable
        SyncError.MISSING_CONNECTION -> R.string.error_missing_connection
        SyncError.LOCAL_NETWORK_DENIED -> R.string.error_local_network_denied
    }

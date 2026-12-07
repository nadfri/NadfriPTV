package io.github.nadfri.nadfriptv.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews

/** What to tell the user for each failure (plan step 5: wrong details, unreachable, expired…). */
@StringRes
fun SyncError.message(): Int =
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

/** « 12 nouveaux films, 3 nouvelles séries », only the kinds that changed; « rien de nouveau » otherwise. */
@Composable
fun syncNewsText(news: SyncNews): String {
    val movies = pluralStringResource(R.plurals.sync_news_movies, news.movies, news.movies)
    val series = pluralStringResource(R.plurals.sync_news_series, news.series, news.series)
    return when {
        news.movies > 0 && news.series > 0 -> stringResource(R.string.sync_news_both, movies, series)
        news.movies > 0 -> movies
        news.series > 0 -> series
        else -> stringResource(R.string.sync_news_none)
    }
}

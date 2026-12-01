package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.network.CatalogException

/** Why connecting or syncing failed, in the terms the screens explain to the user. */
enum class SyncError {
    INVALID_CREDENTIALS,
    ACCOUNT_EXPIRED,
    SERVER_UNREACHABLE,
    SERVER_ERROR,
    INVALID_ADDRESS,
    NOT_A_PLAYLIST,
    FILE_UNREADABLE,
    MISSING_CONNECTION,

    /** The server is on the local network and the user has not allowed it (Android 17 and later). */
    LOCAL_NETWORK_DENIED,
    ;

    /** Worth retrying later on its own: the network or the server may come back. */
    val isTransient get() = this == SERVER_UNREACHABLE || this == SERVER_ERROR

    companion object {
        private const val UNAUTHORIZED = 401
        private const val FORBIDDEN = 403
        private const val NOT_FOUND = 404
        private const val GONE = 410

        fun of(error: Throwable): SyncError =
            when (error) {
                is CatalogException.InvalidCredentials -> INVALID_CREDENTIALS
                is CatalogException.AccountExpired -> ACCOUNT_EXPIRED
                is CatalogException.ServerUnreachable -> SERVER_UNREACHABLE
                is CatalogException.InvalidAddress -> INVALID_ADDRESS
                is CatalogException.LocalNetworkBlocked -> LOCAL_NETWORK_DENIED
                is CatalogException.InvalidResponse -> NOT_A_PLAYLIST
                is CatalogException.HttpError -> ofHttpStatus(error.code)
                is UnreadableFileException -> FILE_UNREADABLE
                is MissingConnectionException -> MISSING_CONNECTION
                else -> SERVER_ERROR
            }

        /** M3U links carry the user name and password: panels answer 401 / 403 when they are wrong. */
        private fun ofHttpStatus(code: Int) =
            when (code) {
                UNAUTHORIZED, FORBIDDEN -> INVALID_CREDENTIALS
                NOT_FOUND, GONE -> INVALID_ADDRESS
                else -> SERVER_ERROR
            }
    }
}

/** The local playlist file is gone, or the app lost the permission to read it. */
class UnreadableFileException(cause: Throwable) : java.io.IOException("The playlist file cannot be read", cause)

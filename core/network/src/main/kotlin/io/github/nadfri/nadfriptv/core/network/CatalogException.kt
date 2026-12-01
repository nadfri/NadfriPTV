package io.github.nadfri.nadfriptv.core.network

import java.io.IOException

/**
 * Every failure of a playlist source, so the UI can show a precise message. Messages never contain
 * the URL: it may embed the user name and password.
 */
sealed class CatalogException(message: String, cause: Throwable? = null) : IOException(message, cause) {
    class InvalidCredentials : CatalogException("The server refused the user name or password")

    class AccountExpired(val expiresAt: Long?) : CatalogException("The subscription has expired")

    class ServerUnreachable(cause: Throwable) : CatalogException("The server could not be reached", cause)

    class HttpError(val code: Int) : CatalogException("The server answered with HTTP status $code")

    class InvalidResponse(cause: Throwable? = null) :
        CatalogException("The server sent something that is not a playlist", cause)

    class InvalidAddress : CatalogException("The server address is not valid")

    /** The server is on the local network, which the user has not allowed the app to reach. */
    class LocalNetworkBlocked : CatalogException("The local network is not allowed")
}

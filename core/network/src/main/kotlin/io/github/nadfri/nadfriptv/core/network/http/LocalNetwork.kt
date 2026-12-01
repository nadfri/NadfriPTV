package io.github.nadfri.nadfriptv.core.network.http

import io.github.nadfri.nadfriptv.core.network.CatalogException
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.Response
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Whether the app may reach the local network. From Android 17 the user grants it (« Appareils à
 * proximité »); before, the Internet permission is enough.
 */
fun interface LocalNetworkAccess {
    fun isAllowed(): Boolean
}

/**
 * Addresses of the local network: private IPv4 ranges, link-local, IPv6 unique local. The device's
 * own loopback stays open on every version.
 */
internal fun InetAddress.isLocalNetwork(): Boolean =
    isSiteLocalAddress || isLinkLocalAddress || (this is Inet6Address && isUniqueLocal())

private fun Inet6Address.isUniqueLocal(): Boolean = (address[0].toInt() and ULA_MASK) == ULA_PREFIX

private const val ULA_MASK = 0xFE
private const val ULA_PREFIX = 0xFC

/**
 * Refuses a server of the local network while the app may not reach it. Android would let the
 * connection time out without a word: this fails at once, with an error the screens can explain.
 * Names are resolved as usual (DNS stays allowed); nothing is looked up while access is allowed.
 */
internal class LocalNetworkInterceptor(
    private val access: LocalNetworkAccess,
    private val dns: Dns = Dns.SYSTEM,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val host = chain.request().url.host
        if (!access.isAllowed() && dns.lookup(host).all { it.isLocalNetwork() }) {
            throw CatalogException.LocalNetworkBlocked()
        }
        return chain.proceed(chain.request())
    }
}

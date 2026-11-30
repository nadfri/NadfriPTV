package io.github.nadfri.nadfriptv.core.domain.onboarding

import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

/** What the user typed on the Connexion screen (SPEC-UX screen 01). */
data class ConnectionForm(
    val kind: PlaylistKind = PlaylistKind.XTREAM,
    val name: String = "",
    val serverUrl: String = ConnectionFormRules.URL_PREFIX,
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = ConnectionFormRules.URL_PREFIX,
    val fileUri: String? = null,
    val fileName: String? = null,
)

enum class FormField { SERVER, USERNAME, PASSWORD, M3U_URL, FILE }

/** Checks and cleans the form before anything is sent to the server. */
object ConnectionFormRules {
    /** Typed in advance in the address fields: long to write with a remote. */
    const val URL_PREFIX = "http://"

    private val defaultPorts = mapOf("http" to 80, "https" to 443)
    private val panelPages = listOf("player_api.php", "get.php", "xmltv.php", "panel_api.php")

    fun missingFields(form: ConnectionForm): Set<FormField> =
        when (form.kind) {
            PlaylistKind.XTREAM ->
                buildSet {
                    if (isEmptyUrl(form.serverUrl)) add(FormField.SERVER)
                    if (form.username.isBlank()) add(FormField.USERNAME)
                    if (form.password.isEmpty()) add(FormField.PASSWORD)
                }
            PlaylistKind.M3U_URL -> if (isEmptyUrl(form.m3uUrl)) setOf(FormField.M3U_URL) else emptySet()
            PlaylistKind.M3U_FILE -> if (form.fileUri == null) setOf(FormField.FILE) else emptySet()
        }

    /** The connection to check, or null while a required field is empty. */
    fun toConnection(form: ConnectionForm): PlaylistConnection? {
        if (missingFields(form).isNotEmpty()) return null
        return when (form.kind) {
            PlaylistKind.XTREAM ->
                PlaylistConnection.Xtream(normalizeServerUrl(form.serverUrl), form.username.trim(), form.password)
            PlaylistKind.M3U_URL -> PlaylistConnection.M3uUrl(withScheme(form.m3uUrl.trim()))
            PlaylistKind.M3U_FILE -> PlaylistConnection.M3uFile(requireNotNull(form.fileUri))
        }
    }

    /** The name typed, else the server's host or the file name; null when there is none (use a default). */
    fun playlistName(form: ConnectionForm): String? {
        form.name
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.let { return it }
        val fallback =
            when (form.kind) {
                PlaylistKind.XTREAM -> hostOf(form.serverUrl)
                PlaylistKind.M3U_URL -> hostOf(form.m3uUrl)
                PlaylistKind.M3U_FILE -> form.fileName?.substringBeforeLast('.')
            }
        return fallback?.takeIf { it.isNotBlank() }
    }

    /**
     * `serveur.net:8080/` and `http://serveur.net:8080/player_api.php?…` both give
     * `http://serveur.net:8080`: users paste what their provider sent them.
     */
    fun normalizeServerUrl(text: String): String {
        var url = withScheme(text.trim()).substringBefore('?').trimEnd('/')
        panelPages.firstOrNull { url.endsWith("/$it", ignoreCase = true) }?.let { url = url.dropLast(it.length + 1) }
        return url.trimEnd('/')
    }

    /**
     * The address field starts with [URL_PREFIX]; a link typed or pasted after it that has its own
     * scheme (`http://https://…`) keeps only that one.
     */
    fun withoutDoubledScheme(text: String): String {
        val rest = text.removePrefix(URL_PREFIX)
        return if (text.startsWith(URL_PREFIX) && rest.contains("://")) rest else text
    }

    /** Blank, or nothing but a scheme like the prefilled `http://`. */
    private fun isEmptyUrl(url: String) = url.trim().substringAfter("://").isEmpty()

    /** A full Xtream link pasted in the server field also gives the user name and password. */
    fun xtreamLinkOf(text: String): PlaylistConnection.Xtream? {
        val params = parse(withScheme(text.trim()))?.rawQuery?.let(::queryParams).orEmpty()
        val username = params["username"]?.takeIf { it.isNotEmpty() }
        val password = params["password"]?.takeIf { it.isNotEmpty() }
        return if (username != null && password != null) {
            PlaylistConnection.Xtream(normalizeServerUrl(text), username, password)
        } else {
            null
        }
    }

    private fun queryParams(query: String): Map<String, String> =
        query
            .split('&')
            .mapNotNull { pair ->
                val key = pair.substringBefore('=', missingDelimiterValue = "")
                key.takeIf { it.isNotEmpty() }?.let {
                    it to URLDecoder.decode(pair.substringAfter('='), Charsets.UTF_8.name())
                }
            }.toMap()

    private fun withScheme(url: String) =
        if (url.isEmpty() || url.contains("://")) url else "http://$url"

    private fun hostOf(url: String): String? {
        val uri = parse(withScheme(url.trim()))
        val host = uri?.host ?: return null
        val port = uri.port.takeIf { it > 0 && it != defaultPorts[uri.scheme] }
        return if (port != null) "$host:$port" else host
    }

    private fun parse(url: String): URI? =
        try {
            URI(url)
        } catch (_: URISyntaxException) {
            null
        }
}

package io.github.nadfri.nadfriptv.core.domain.onboarding

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import org.junit.Test

/** SPEC-UX screen 01: Xtream, M3U link or local file. */
class ConnectionFormTest {
    private val xtream =
        ConnectionForm(serverUrl = "serveur.example.test:8080", username = " demo ", password = "secret")

    @Test
    fun `required fields depend on the kind of playlist`() {
        assertThat(ConnectionFormRules.missingFields(ConnectionForm()))
            .containsExactly(FormField.SERVER, FormField.USERNAME, FormField.PASSWORD)
        assertThat(ConnectionFormRules.missingFields(ConnectionForm(kind = PlaylistKind.M3U_URL)))
            .containsExactly(FormField.M3U_URL)
        assertThat(ConnectionFormRules.missingFields(ConnectionForm(kind = PlaylistKind.M3U_FILE)))
            .containsExactly(FormField.FILE)
        assertThat(ConnectionFormRules.toConnection(ConnectionForm())).isNull()
    }

    @Test
    fun `the address fields start with http and that alone counts as empty`() {
        val form = ConnectionForm()
        assertThat(form.serverUrl).isEqualTo("http://")
        assertThat(ConnectionFormRules.missingFields(form.copy(username = "u", password = "p")))
            .containsExactly(FormField.SERVER)
        assertThat(ConnectionFormRules.missingFields(ConnectionForm(kind = PlaylistKind.M3U_URL, m3uUrl = "https://")))
            .containsExactly(FormField.M3U_URL)
    }

    @Test
    fun `a link with its own scheme typed after the prefix keeps only its scheme`() {
        assertThat(ConnectionFormRules.withoutDoubledScheme("http://https://tv.example.test"))
            .isEqualTo("https://tv.example.test")
        assertThat(
            ConnectionFormRules.withoutDoubledScheme("http://tv.example.test"),
        ).isEqualTo("http://tv.example.test")
        assertThat(ConnectionFormRules.withoutDoubledScheme("http://")).isEqualTo("http://")
    }

    @Test
    fun `the server address is cleaned up, the password kept as typed`() {
        assertThat(ConnectionFormRules.toConnection(xtream))
            .isEqualTo(PlaylistConnection.Xtream("http://serveur.example.test:8080", "demo", "secret"))
        assertThat(ConnectionFormRules.normalizeServerUrl(" https://tv.example.test/player_api.php?username=a "))
            .isEqualTo("https://tv.example.test")
        assertThat(
            ConnectionFormRules.normalizeServerUrl("http://tv.example.test:80/sub//"),
        ).isEqualTo("http://tv.example.test:80/sub")
        assertThat(ConnectionFormRules.toConnection(xtream.copy(password = " p ")))
            .isEqualTo(PlaylistConnection.Xtream("http://serveur.example.test:8080", "demo", " p "))
    }

    @Test
    fun `a full Xtream link pasted as the server gives the user name and password`() {
        val link = "http://tv.example.test:8080/get.php?username=jean&password=p%40ss&type=m3u_plus&output=ts"

        assertThat(ConnectionFormRules.xtreamLinkOf(link))
            .isEqualTo(PlaylistConnection.Xtream("http://tv.example.test:8080", "jean", "p@ss"))
        assertThat(ConnectionFormRules.xtreamLinkOf("http://tv.example.test:8080")).isNull()
        assertThat(ConnectionFormRules.xtreamLinkOf("http://tv.example.test/get.php?username=jean")).isNull()
        assertThat(ConnectionFormRules.xtreamLinkOf("http://exa mple/?username=a&password=b")).isNull()
    }

    @Test
    fun `an M3U link gets a scheme, a file keeps its content URI`() {
        assertThat(
            ConnectionFormRules.toConnection(
                ConnectionForm(kind = PlaylistKind.M3U_URL, m3uUrl = " list.example.test/a.m3u "),
            ),
        ).isEqualTo(PlaylistConnection.M3uUrl("http://list.example.test/a.m3u"))
        assertThat(
            ConnectionFormRules.toConnection(ConnectionForm(kind = PlaylistKind.M3U_FILE, fileUri = "content://x/1")),
        ).isEqualTo(PlaylistConnection.M3uFile("content://x/1"))
    }

    @Test
    fun `the name falls back to the host or the file name`() {
        assertThat(ConnectionFormRules.playlistName(xtream.copy(name = "  Salon "))).isEqualTo("Salon")
        assertThat(ConnectionFormRules.playlistName(xtream)).isEqualTo("serveur.example.test:8080")
        assertThat(
            ConnectionFormRules.playlistName(
                ConnectionForm(kind = PlaylistKind.M3U_URL, m3uUrl = "https://list.example.test:443/a.m3u"),
            ),
        ).isEqualTo("list.example.test")
        assertThat(
            ConnectionFormRules.playlistName(ConnectionForm(kind = PlaylistKind.M3U_FILE, fileName = "famille.m3u")),
        ).isEqualTo("famille")
        assertThat(ConnectionFormRules.playlistName(ConnectionForm(kind = PlaylistKind.M3U_FILE))).isNull()
    }
}

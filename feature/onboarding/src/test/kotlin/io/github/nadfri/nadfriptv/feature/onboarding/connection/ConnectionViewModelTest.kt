package io.github.nadfri.nadfriptv.feature.onboarding.connection

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.ConnectResult
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistConnector
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.domain.onboarding.FormField
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class ConnectionViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private class FakeConnector : PlaylistConnector {
        val calls = mutableListOf<Pair<String, PlaylistConnection>>()
        var answer = CompletableDeferred<ConnectResult>()

        override suspend fun connect(name: String, connection: PlaylistConnection): ConnectResult {
            calls += name to connection
            return answer.await()
        }
    }

    private val connector = FakeConnector()
    private val viewModel = ConnectionViewModel(connector)

    private fun fillXtream() {
        viewModel.onServerChange("tv.example.test:8080")
        viewModel.onUsernameChange("demo")
        viewModel.onPasswordChange("secret")
    }

    @Test
    fun `empty required fields are flagged only after trying to connect, and nothing is sent`() =
        runTest {
            viewModel.uiState.test {
                assertThat(awaitItem().missing).isEmpty()

                viewModel.onConnect(defaultName = "Ma playlist")
                assertThat(
                    awaitItem().missing,
                ).containsExactly(FormField.SERVER, FormField.USERNAME, FormField.PASSWORD)

                viewModel.onUsernameChange("demo")
                assertThat(awaitItem().missing).containsExactly(FormField.SERVER, FormField.PASSWORD)
            }
            assertThat(connector.calls).isEmpty()
        }

    @Test
    fun `connecting shows progress, then moves on to the sync of the new playlist`() =
        runTest {
            fillXtream()
            viewModel.uiState.test {
                skipItems(1)

                viewModel.onConnect(defaultName = "Ma playlist")
                assertThat(awaitItem().connecting).isTrue()

                connector.answer.complete(ConnectResult.Connected(playlistId = 7))
                val connected = awaitItem()
                assertThat(connected.connecting).isFalse()
                assertThat(connected.connectedPlaylistId).isEqualTo(7)

                viewModel.onConnectedHandled()
                assertThat(awaitItem().connectedPlaylistId).isNull()
            }
            assertThat(connector.calls.single())
                .isEqualTo(
                    "tv.example.test:8080" to
                        PlaylistConnection.Xtream(
                            "http://tv.example.test:8080",
                            "demo",
                            "secret",
                        ),
                )
        }

    @Test
    fun `plan step 5 - a refused connection is explained and cleared by the next edit`() =
        runTest {
            fillXtream()
            connector.answer.complete(ConnectResult.Failed(SyncError.INVALID_CREDENTIALS))
            viewModel.uiState.test {
                skipItems(1)
                viewModel.onConnect(defaultName = "Ma playlist")
                assertThat(awaitItem().connecting).isTrue()
                assertThat(awaitItem().error).isEqualTo(SyncError.INVALID_CREDENTIALS)

                viewModel.onPasswordChange("other")
                assertThat(awaitItem().error).isNull()
            }
        }

    @Test
    fun `a server on the local network asks for the permission, then connects once it is granted`() =
        runTest {
            fillXtream()
            connector.answer.complete(ConnectResult.Failed(SyncError.LOCAL_NETWORK_DENIED))
            viewModel.uiState.test {
                skipItems(1)
                viewModel.onConnect(defaultName = "Ma playlist")
                assertThat(awaitItem().connecting).isTrue()
                assertThat(awaitItem().askLocalNetwork).isTrue()

                connector.answer = CompletableDeferred(ConnectResult.Connected(playlistId = 4))
                viewModel.onLocalNetworkAnswer(granted = true, defaultName = "Ma playlist")
                assertThat(awaitItem().askLocalNetwork).isFalse()
                assertThat(awaitItem().connecting).isTrue()
                assertThat(awaitItem().connectedPlaylistId).isEqualTo(4)
            }
            assertThat(connector.calls).hasSize(2)
        }

    @Test
    fun `a refused local network permission keeps the error that tells where to allow it`() =
        runTest {
            fillXtream()
            connector.answer.complete(ConnectResult.Failed(SyncError.LOCAL_NETWORK_DENIED))
            viewModel.uiState.test {
                skipItems(1)
                viewModel.onConnect(defaultName = "Ma playlist")
                skipItems(1)
                assertThat(awaitItem().askLocalNetwork).isTrue()

                viewModel.onLocalNetworkAnswer(granted = false, defaultName = "Ma playlist")
                val refused = awaitItem()
                assertThat(refused.askLocalNetwork).isFalse()
                assertThat(refused.error).isEqualTo(SyncError.LOCAL_NETWORK_DENIED)
            }
            assertThat(connector.calls).hasSize(1)
        }

    @Test
    fun `a pasted Xtream link fills the user name and password`() {
        viewModel.onServerChange("http://tv.example.test:8080/get.php?username=jean&password=pw&type=m3u_plus")

        val form = viewModel.uiState.value.form
        assertThat(form.serverUrl).isEqualTo("http://tv.example.test:8080")
        assertThat(form.username).isEqualTo("jean")
        assertThat(form.password).isEqualTo("pw")
    }

    @Test
    fun `a local file, and the default name when nothing gives one`() =
        runTest {
            viewModel.onKindChange(PlaylistKind.M3U_FILE)
            viewModel.onFilePicked("content://docs/12", displayName = null)
            connector.answer.complete(ConnectResult.Connected(3))

            viewModel.uiState.test {
                skipItems(1)
                viewModel.onConnect(defaultName = "Ma playlist")
                assertThat(awaitItem().connecting).isTrue()
                assertThat(awaitItem().connectedPlaylistId).isEqualTo(3)
            }

            assertThat(connector.calls.single()).isEqualTo(
                "Ma playlist" to PlaylistConnection.M3uFile("content://docs/12"),
            )
        }
}

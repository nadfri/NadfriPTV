package io.github.nadfri.nadfriptv.feature.onboarding.connection

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.ConnectResult
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistConnector
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.domain.onboarding.ConnectionForm
import io.github.nadfri.nadfriptv.core.domain.onboarding.ConnectionFormRules
import io.github.nadfri.nadfriptv.core.domain.onboarding.FormField
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class ConnectionUiState(
    val form: ConnectionForm = ConnectionForm(),
    /** Empty required fields, shown only once the user tried to connect. */
    val missing: Set<FormField> = emptySet(),
    val connecting: Boolean = false,
    val error: SyncError? = null,
    /** The server is on the local network: the screen asks Android for the permission, then answers. */
    val askLocalNetwork: Boolean = false,
    /** Set once connected: the screen moves on to the sync of this playlist. */
    val connectedPlaylistId: Long? = null,
)

@HiltViewModel
class ConnectionViewModel
    @Inject
    constructor(private val connector: PlaylistConnector) : ViewModel() {
        private val state = MutableStateFlow(ConnectionUiState())
        val uiState: StateFlow<ConnectionUiState> = state.asStateFlow()

        fun onKindChange(kind: PlaylistKind) = edit { it.copy(kind = kind) }

        fun onNameChange(name: String) = edit { it.copy(name = name) }

        /** A full Xtream link pasted here fills the user name and password too. */
        fun onServerChange(typed: String) =
            edit { form ->
                val text = ConnectionFormRules.withoutDoubledScheme(typed)
                val link = ConnectionFormRules.xtreamLinkOf(text)
                if (link == null) {
                    form.copy(serverUrl = text)
                } else {
                    form.copy(serverUrl = link.serverUrl, username = link.username, password = link.password)
                }
            }

        fun onUsernameChange(username: String) = edit { it.copy(username = username) }

        fun onPasswordChange(password: String) = edit { it.copy(password = password) }

        fun onM3uUrlChange(url: String) = edit { it.copy(m3uUrl = ConnectionFormRules.withoutDoubledScheme(url)) }

        fun onFilePicked(uri: String, displayName: String?) = edit { it.copy(fileUri = uri, fileName = displayName) }

        /** [defaultName] names the playlist when the user typed none and nothing else gives one. */
        fun onConnect(defaultName: String) {
            val current = state.value
            if (current.connecting) return
            val connection = ConnectionFormRules.toConnection(current.form)
            if (connection == null) {
                state.update { it.copy(missing = ConnectionFormRules.missingFields(it.form), error = null) }
                return
            }
            state.update { it.copy(connecting = true, missing = emptySet(), error = null) }
            val name = ConnectionFormRules.playlistName(current.form) ?: defaultName
            viewModelScope.launch {
                when (val result = connector.connect(name, connection)) {
                    is ConnectResult.Connected ->
                        state.update { it.copy(connecting = false, connectedPlaylistId = result.playlistId) }
                    is ConnectResult.Failed ->
                        state.update {
                            it.copy(
                                connecting = false,
                                error = result.error,
                                askLocalNetwork = result.error == SyncError.LOCAL_NETWORK_DENIED,
                            )
                        }
                }
            }
        }

        /**
         * Answer to the local network permission: granted, the connection starts again on its own;
         * refused, the error stays and tells where to allow it.
         */
        fun onLocalNetworkAnswer(
            granted: Boolean,
            defaultName: String,
        ) {
            state.update { it.copy(askLocalNetwork = false) }
            if (granted) onConnect(defaultName)
        }

        /** The screen has moved on; going back to it shows a fresh form state. */
        fun onConnectedHandled() = state.update { it.copy(connectedPlaylistId = null) }

        private fun edit(transform: (ConnectionForm) -> ConnectionForm) =
            state.update { current ->
                val form = transform(current.form)
                // A field the user just filled is no longer flagged; the server error is outdated.
                val missing = current.missing.intersect(ConnectionFormRules.missingFields(form))
                current.copy(form = form, missing = missing, error = if (form == current.form) current.error else null)
            }
    }

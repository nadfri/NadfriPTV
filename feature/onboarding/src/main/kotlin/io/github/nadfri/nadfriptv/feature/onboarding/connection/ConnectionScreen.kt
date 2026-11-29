package io.github.nadfri.nadfriptv.feature.onboarding.connection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTextField
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.onboarding.ConnectionForm
import io.github.nadfri.nadfriptv.core.domain.onboarding.FormField
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.feature.onboarding.R
import io.github.nadfri.nadfriptv.feature.onboarding.message

/** Everything the Connexion screen can ask for. */
@Immutable
class ConnectionActions(
    val onKindChange: (PlaylistKind) -> Unit,
    val onNameChange: (String) -> Unit,
    val onServerChange: (String) -> Unit,
    val onUsernameChange: (String) -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onM3uUrlChange: (String) -> Unit,
    val onPickFile: () -> Unit,
    val onConnect: () -> Unit,
)

private val Kinds = listOf(PlaylistKind.XTREAM, PlaylistKind.M3U_URL, PlaylistKind.M3U_FILE)

/** SPEC-UX screen 01: Xtream (server, user name, password), M3U link, or local file. */
@Composable
fun ConnectionScreen(
    state: ConnectionUiState,
    actions: ConnectionActions,
    modifier: Modifier = Modifier,
    noFilePicker: Boolean = false,
) {
    Row(modifier.fillMaxSize().background(NpTheme.colors.background)) {
        IntroPanel(Modifier.width(380.dp).fillMaxHeight())
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 60.dp, vertical = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl, Alignment.CenterVertically),
        ) {
            NpTabs(
                labels =
                    listOf(
                        stringResource(R.string.connection_kind_xtream),
                        stringResource(R.string.connection_kind_m3u),
                        stringResource(R.string.connection_kind_file),
                    ),
                selectedIndex = Kinds.indexOf(state.form.kind),
                onSelect = { actions.onKindChange(Kinds[it]) },
            )
            ConnectionFields(state, actions, noFilePicker)
            ConnectRow(state, actions.onConnect)
            KeyHints()
        }
    }
}

@Composable
private fun IntroPanel(modifier: Modifier) {
    Column(
        modifier = modifier.background(NpTheme.colors.surface1).padding(horizontal = 48.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXxl),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        ) {
            Box(
                Modifier.size(28.dp).background(NpTheme.colors.accent, NpDimens.MediumShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    NpIcons.Play,
                    contentDescription = null,
                    tint = NpTheme.colors.onAccent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(stringResource(R.string.onboarding_brand), style = MaterialTheme.typography.headlineLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
            Text(stringResource(R.string.connection_title), style = MaterialTheme.typography.displayLarge)
            Text(
                stringResource(R.string.connection_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = NpTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ConnectionFields(
    state: ConnectionUiState,
    actions: ConnectionActions,
    noFilePicker: Boolean,
) {
    val form = state.form
    val firstRequired = remember { FocusRequester() }
    // The screen opens on the server field (the name is optional); changing tab keeps the focus there.
    LaunchedEffect(Unit) { firstRequired.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
        NpTextField(
            value = form.name,
            onValueChange = actions.onNameChange,
            label = stringResource(R.string.connection_field_name),
            placeholder = stringResource(R.string.connection_field_name_hint),
            modifier = Modifier.fillMaxWidth(),
        )
        when (form.kind) {
            PlaylistKind.XTREAM -> XtreamFields(form, state.missing, actions, firstRequired)
            PlaylistKind.M3U_URL ->
                NpTextField(
                    value = form.m3uUrl,
                    onValueChange = actions.onM3uUrlChange,
                    label = stringResource(R.string.connection_field_m3u),
                    placeholder = stringResource(R.string.connection_field_m3u_hint),
                    error = requiredError(FormField.M3U_URL, state.missing),
                    imeAction = ImeAction.Done,
                    onDone = actions.onConnect,
                    modifier = Modifier.fillMaxWidth().focusRequester(firstRequired),
                )
            PlaylistKind.M3U_FILE ->
                FileChoice(form.fileName, state.missing, noFilePicker, actions.onPickFile, firstRequired)
        }
    }
}

@Composable
private fun XtreamFields(
    form: ConnectionForm,
    missing: Set<FormField>,
    actions: ConnectionActions,
    serverFocus: FocusRequester,
) {
    NpTextField(
        value = form.serverUrl,
        onValueChange = actions.onServerChange,
        label = stringResource(R.string.connection_field_server),
        placeholder = stringResource(R.string.connection_field_server_hint),
        error = requiredError(FormField.SERVER, missing),
        modifier = Modifier.fillMaxWidth().focusRequester(serverFocus),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
        NpTextField(
            value = form.username,
            onValueChange = actions.onUsernameChange,
            label = stringResource(R.string.connection_field_username),
            placeholder = stringResource(R.string.connection_field_username_hint),
            error = requiredError(FormField.USERNAME, missing),
            modifier = Modifier.weight(1f),
        )
        NpTextField(
            value = form.password,
            onValueChange = actions.onPasswordChange,
            label = stringResource(R.string.connection_field_password),
            isPassword = true,
            error = requiredError(FormField.PASSWORD, missing),
            imeAction = ImeAction.Done,
            onDone = actions.onConnect,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun requiredError(
    field: FormField,
    missing: Set<FormField>,
): String? = if (field in missing) stringResource(R.string.connection_required) else null

@Composable
private fun FileChoice(
    fileName: String?,
    missing: Set<FormField>,
    noFilePicker: Boolean,
    onPickFile: () -> Unit,
    focusRequester: FocusRequester,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
        Text(
            stringResource(R.string.connection_field_file),
            style = MaterialTheme.typography.labelMedium,
            color = NpTheme.colors.textSecondary,
        )
        NpButton(
            text = fileName ?: stringResource(R.string.connection_pick_file),
            onClick = onPickFile,
            icon = NpIcons.File,
            modifier = Modifier.focusRequester(focusRequester),
        )
        val note =
            when {
                noFilePicker -> stringResource(R.string.connection_no_file_picker)
                FormField.FILE in missing -> stringResource(R.string.connection_required)
                else -> stringResource(R.string.connection_file_hint)
            }
        val alert = noFilePicker || FormField.FILE in missing
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = if (alert) NpTheme.colors.live else NpTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun ConnectRow(
    state: ConnectionUiState,
    onConnect: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NpButton(
                text =
                    stringResource(
                        if (state.connecting) R.string.connection_connecting else R.string.connection_connect,
                    ),
                onClick = onConnect,
                icon = NpIcons.ArrowRight,
            )
            Text(
                stringResource(R.string.connection_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = NpTheme.colors.textSecondary,
            )
        }
        state.error?.let { error ->
            Text(
                stringResource(error.message()),
                style = MaterialTheme.typography.bodyMedium,
                color = NpTheme.colors.live,
            )
        }
    }
}

@Composable
private fun KeyHints() {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
        listOf(R.string.connection_key_fields, R.string.connection_key_ok, R.string.connection_key_back).forEach {
            Text(
                stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = NpTheme.colors.textTertiary,
            )
        }
    }
}

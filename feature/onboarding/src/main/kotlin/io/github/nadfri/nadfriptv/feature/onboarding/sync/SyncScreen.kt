package io.github.nadfri.nadfriptv.feature.onboarding.sync

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.feature.onboarding.R
import io.github.nadfri.nadfriptv.feature.onboarding.message
import java.text.NumberFormat

/** SPEC-UX screen 02: progress per content type; live TV is usable before the rest is in. */
@Composable
fun SyncScreen(
    state: SyncUiState,
    onStartWatching: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(NpTheme.colors.background), contentAlignment = Alignment.Center) {
        Column(Modifier.width(540.dp), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
            Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
                if (state.playlistName.isNotEmpty()) {
                    Text(
                        stringResource(R.string.sync_playlist, state.playlistName).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = NpTheme.colors.textSecondary,
                    )
                }
                Text(stringResource(R.string.sync_title), style = MaterialTheme.typography.displayLarge)
                Text(
                    stringResource(R.string.sync_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NpTheme.colors.textSecondary,
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(NpTheme.colors.surface1, NpDimens.LargeShape)
                    .padding(horizontal = 20.dp, vertical = NpDimens.SpaceS),
            ) {
                state.rows.forEach { SyncRowView(it, state.waitingForNetwork) }
            }
            Footer(state, onStartWatching, onRetry)
        }
    }
}

@Composable
private fun SyncRowView(
    row: SyncRow,
    waitingForNetwork: Boolean,
) {
    val colors = NpTheme.colors
    val (icon, tint) =
        when (row.progress) {
            TypeProgress.Waiting -> NpIcons.Clock to colors.textTertiary
            is TypeProgress.Running -> NpIcons.Refresh to colors.accent
            is TypeProgress.Done -> NpIcons.Check to colors.success
        }
    Row(
        Modifier.padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).background(tint.copy(alpha = 0.16f), NpDimens.PillShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(row.type.label()),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    meta(row, waitingForNetwork),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (row.progress == TypeProgress.Waiting) colors.textTertiary else colors.textSecondary,
                )
            }
            when (row.progress) {
                TypeProgress.Waiting -> NpProgressBar(fraction = 0f)
                is TypeProgress.Running -> NpProgressBar(fraction = null)
                is TypeProgress.Done -> NpProgressBar(fraction = 1f, color = colors.success)
            }
        }
    }
}

@Composable
private fun meta(
    row: SyncRow,
    waitingForNetwork: Boolean,
): String {
    val format = rememberNpNumberFormat()
    return when (val progress = row.progress) {
        TypeProgress.Waiting ->
            stringResource(if (waitingForNetwork) R.string.sync_waiting_network else R.string.sync_waiting)
        is TypeProgress.Running -> count(row.type, progress.items, format)
        is TypeProgress.Done ->
            stringResource(
                R.string.sync_done_with_categories,
                count(row.type, progress.items, format),
                pluralStringResource(
                    R.plurals.sync_count_categories,
                    progress.categories,
                    format.format(progress.categories),
                ),
            )
    }
}

@Composable
private fun count(
    type: ContentType,
    items: Int,
    format: NumberFormat,
): String {
    val plural =
        when (type) {
            ContentType.LIVE -> R.plurals.sync_count_live
            ContentType.MOVIE -> R.plurals.sync_count_movies
            ContentType.SERIES -> R.plurals.sync_count_series
        }
    return pluralStringResource(plural, items, format.format(items))
}

private fun ContentType.label() =
    when (this) {
        ContentType.LIVE -> R.string.sync_live
        ContentType.MOVIE -> R.string.sync_movies
        ContentType.SERIES -> R.string.sync_series
    }

@Composable
private fun Footer(
    state: SyncUiState,
    onStartWatching: () -> Unit,
    onRetry: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val error = state.error
    val showButton = error != null || state.canStartWatching
    LaunchedEffect(showButton, error) { if (showButton) focus.requestFocus() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            error != null -> FooterButton(R.string.sync_retry, NpIcons.Refresh, onRetry, focus)
            state.canStartWatching -> FooterButton(R.string.sync_start_watching, NpIcons.Play, onStartWatching, focus)
        }
        Text(
            footerNote(state),
            style = MaterialTheme.typography.bodyMedium,
            color = if (error != null) NpTheme.colors.live else NpTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FooterButton(
    @StringRes text: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    focus: FocusRequester,
) {
    NpButton(
        stringResource(text),
        onClick = onClick,
        style = NpButtonStyle.Primary,
        icon = icon,
        modifier = Modifier.focusRequester(focus),
    )
}

@Composable
private fun footerNote(state: SyncUiState): String {
    val error = state.error
    return when {
        error != null -> stringResource(error.message())
        state.finished -> stringResource(R.string.sync_ready)
        state.canStartWatching -> stringResource(R.string.sync_continues)
        else -> stringResource(R.string.sync_live_first)
    }
}

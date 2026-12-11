package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.ui.elapsedText
import io.github.nadfri.nadfriptv.core.ui.message
import io.github.nadfri.nadfriptv.core.ui.syncNewsText

/**
 * The update line at the top of Home, on the right of the first row's title: each step of a running
 * update with what it has read, what the last update brought, or why it failed; the button beside it
 * starts one, or tries again.
 */
@Composable
internal fun UpdateLine(
    update: UpdateState,
    now: Long,
    onUpdateNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f, fill = false).widthIn(max = TextMaxWidth),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        ) {
            Text(
                headline(update, now),
                style = MaterialTheme.typography.bodyMedium,
                color = if (update is UpdateState.Failed) NpTheme.colors.live else NpTheme.colors.textTertiary,
            )
            if (update is UpdateState.Failed) {
                Text(
                    stringResource(update.error.message()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NpTheme.colors.textTertiary,
                    textAlign = TextAlign.End,
                )
            }
            if (update.busy) NpProgressBar(fraction = null, modifier = Modifier.width(BarWidth))
        }
        // Kept while updating, OK then does nothing: removed, it took the focus away to the rail.
        NpButton(
            stringResource(buttonLabel(update)),
            onClick = { if (!update.busy) onUpdateNow() },
            icon = NpIcons.Refresh,
        )
    }
}

@Composable
private fun headline(
    update: UpdateState,
    now: Long,
): String =
    when (update) {
        UpdateState.WaitingForNetwork -> stringResource(R.string.home_waiting_network)
        is UpdateState.Running -> stepsText(update.progress, update.only)
        is UpdateState.Failed -> stringResource(R.string.home_update_failed)
        is UpdateState.Idle ->
            when {
                update.lastSyncAt == null -> stringResource(R.string.home_never_updated)
                update.news == null ->
                    stringResource(R.string.home_last_update, elapsedText(update.lastSyncAt, now))
                else ->
                    stringResource(
                        R.string.home_last_update_news,
                        elapsedText(update.lastSyncAt, now),
                        syncNewsText(update.news),
                    )
            }
    }

/** « Chaînes ✓ 1 240 · Films 3 120… · Séries en attente »; « Films 3 120… » when [only] films are updated. */
@Composable
private fun stepsText(progress: SyncProgress, only: ContentType?): String {
    val format = rememberNpNumberFormat()
    return ContentType.entries
        .filter { only == null || it == only }
        .map { type ->
            val name = stringResource(type.stepName())
            when (val step = progress[type]) {
                TypeProgress.Waiting -> stringResource(R.string.home_step_waiting, name)
                is TypeProgress.Running -> stringResource(R.string.home_step_running, name, format.format(step.items))
                is TypeProgress.Done -> stringResource(R.string.home_step_done, name, format.format(step.items))
            }
        }.joinToString(STEP_SEPARATOR)
}

private fun ContentType.stepName(): Int =
    when (this) {
        ContentType.LIVE -> R.string.home_step_live
        ContentType.MOVIE -> R.string.home_step_movies
        ContentType.SERIES -> R.string.home_step_series
    }

private fun buttonLabel(update: UpdateState): Int =
    when {
        update.busy -> R.string.home_updating_button
        update is UpdateState.Failed -> R.string.home_retry
        else -> R.string.home_update_now
    }

private const val STEP_SEPARATOR = " · "
private val TextMaxWidth = 640.dp
private val BarWidth = 240.dp

/**
 * [content] with the [updateLine] on its right: at the top of the hero, or level with the bottom of a
 * row's title and growing upwards, so that it never makes the title taller than it is.
 */
@Composable
internal fun BesideUpdateLine(
    updateLine: @Composable (Modifier) -> Unit,
    onTop: Boolean,
    content: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        verticalAlignment = if (onTop) Alignment.Top else Alignment.Bottom,
    ) {
        content()
        updateLine(Modifier.weight(1f).then(if (onTop) Modifier else Modifier.overflowUp()))
    }
}

/** Takes no height: drawn upwards from where it is placed. */
private fun Modifier.overflowUp(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        layout(placeable.width, 0) { placeable.place(0, -placeable.height) }
    }

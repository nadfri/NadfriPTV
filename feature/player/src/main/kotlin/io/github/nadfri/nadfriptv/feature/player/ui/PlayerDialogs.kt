package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.playback.PlayerTimings
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.feature.player.NextUpUi
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerOverlay
import io.github.nadfri.nadfriptv.feature.player.PlayerProblem
import io.github.nadfri.nadfriptv.feature.player.R

/**
 * Screen 11: resume or start over, started on its own after 6 s. ◀ ▶ move the position by 30 s
 * (an estimate from another player is adjusted that way before it is saved).
 */
@Composable
internal fun ResumeWindow(
    title: String,
    resume: PlayerOverlay.Resume,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    DialogBox(modifier) {
        ResumeTexts(title, resume)
        val label = if (resume.estimated) R.string.player_estimated_save else R.string.player_resume_at
        NpButton(
            stringResource(label, clockText(resume.positionMs)),
            { onEvent(PlayerEvent.ResumeHere) },
            Modifier.adjustWithArrows(onEvent).focusRequester(focus),
            style = NpButtonStyle.Primary,
            icon = NpIcons.Play,
        )
        if (!resume.estimated) {
            NpButton(stringResource(R.string.player_resume_from_start), { onEvent(PlayerEvent.ResumeFromStart) })
        }
        val hint = resume.secondsLeft?.let { stringResource(R.string.player_resume_countdown, it) }
        Text(
            hint ?: stringResource(R.string.player_resume_adjust),
            style = MaterialTheme.typography.bodySmall,
            color = NpTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun ResumeTexts(title: String, resume: PlayerOverlay.Resume) {
    Text(clockText(resume.positionMs), style = MaterialTheme.typography.displaySmall, color = NpTheme.colors.accent)
    Text(title, style = MaterialTheme.typography.titleLarge)
    val heading = if (resume.estimated) R.string.player_estimated_title else R.string.player_resume_title
    Text(stringResource(heading), style = MaterialTheme.typography.bodyLarge)
    Text(
        if (resume.estimated) {
            stringResource(R.string.player_estimated_hint)
        } else {
            stringResource(R.string.player_resume_stopped, clockText(resume.positionMs), clockText(resume.durationMs))
        },
        style = MaterialTheme.typography.bodyMedium,
        color = NpTheme.colors.textSecondary,
    )
}

/** ◀ ▶ move the position to resume by 30 s instead of moving the focus. */
private fun Modifier.adjustWithArrows(onEvent: (PlayerEvent) -> Unit) =
    onPreviewKeyEvent { event ->
        val step =
            when (event.key) {
                Key.DirectionLeft -> -PlayerTimings.SEEK_STEP_MS
                Key.DirectionRight -> PlayerTimings.SEEK_STEP_MS
                else -> null
            }
        if (step != null && event.type == KeyEventType.KeyDown) onEvent(PlayerEvent.AdjustResume(step))
        step != null
    }

/** The « Épisode suivant dans 6 s » card, bottom right, over the credits. */
@Composable
internal fun NextUpCard(nextUp: NextUpUi, onEvent: (PlayerEvent) -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(modifier.fillMaxSize().padding(horizontal = NpDimens.SafeHorizontal, vertical = 96.dp), Alignment.BottomEnd) {
        Column(
            Modifier
                .width(300.dp)
                .background(NpTheme.colors.surface1, NpDimens.LargeShape)
                .padding(NpDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        ) {
            Text(
                stringResource(R.string.player_next_up, nextUp.secondsLeft),
                style = MaterialTheme.typography.labelLarge,
                color = NpTheme.colors.accent,
            )
            Text(
                stringResource(R.string.player_episode_short, nextUp.episode.number, nextUp.episode.title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
                NpButton(
                    stringResource(R.string.player_next_up_now),
                    { onEvent(PlayerEvent.NextUpNow) },
                    Modifier.focusRequester(focus),
                    style = NpButtonStyle.Primary,
                )
                NpButton(stringResource(R.string.player_cancel), { onEvent(PlayerEvent.NextUpCancel) })
            }
        }
    }
}

/** What went wrong, and a way to try again. */
@Composable
internal fun ProblemMessage(
    problem: PlayerProblem,
    code: Int?,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(problem) { focus.requestFocus() }
    DialogBox(modifier) {
        Text(problemText(problem, code), style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
            NpButton(
                stringResource(R.string.player_retry),
                { onEvent(PlayerEvent.Retry) },
                Modifier.focusRequester(focus),
                style = NpButtonStyle.Primary,
            )
            if (problem in streamProblems) {
                NpButton(stringResource(R.string.player_open_with), { onEvent(PlayerEvent.OpenChooser) })
            }
            NpButton(stringResource(R.string.player_back), { onEvent(PlayerEvent.Back) })
        }
    }
}

@Composable
internal fun problemText(problem: PlayerProblem, code: Int?): String =
    when (problem) {
        PlayerProblem.NOT_FOUND -> stringResource(R.string.player_problem_not_found)
        PlayerProblem.NO_CONNECTION -> stringResource(R.string.player_problem_no_connection)
        PlayerProblem.NETWORK -> stringResource(R.string.player_problem_network)
        PlayerProblem.LIVE_TIMEOUT -> stringResource(R.string.player_problem_live_timeout)
        PlayerProblem.REFUSED -> stringResource(R.string.player_problem_refused, code ?: 0)
        PlayerProblem.UNSUPPORTED -> stringResource(R.string.player_problem_unsupported)
        PlayerProblem.OTHER -> stringResource(R.string.player_problem_other)
    }

/** Problems of the stream itself, where another player may do better. */
private val streamProblems =
    setOf(PlayerProblem.NETWORK, PlayerProblem.LIVE_TIMEOUT, PlayerProblem.REFUSED, PlayerProblem.UNSUPPORTED)

@Composable
internal fun DialogBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(DialogScrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(min = 400.dp, max = 560.dp)
                .width(IntrinsicSize.Max)
                .background(NpTheme.colors.surface1, NpDimens.LargeShape)
                .padding(horizontal = NpDimens.SpaceXxl, vertical = NpDimens.SpaceXl),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
            horizontalAlignment = Alignment.Start,
        ) { content() }
    }
}

private val DialogScrim =
    androidx.compose.ui.graphics.Color.Black
        .copy(alpha = 0.7f)

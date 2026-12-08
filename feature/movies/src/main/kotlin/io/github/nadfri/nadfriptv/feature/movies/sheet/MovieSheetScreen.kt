package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSheetBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.FavoriteButton
import io.github.nadfri.nadfriptv.core.ui.SheetCredits
import io.github.nadfri.nadfriptv.core.ui.SheetCreditsPlaceholder
import io.github.nadfri.nadfriptv.core.ui.SheetDetailsColumn
import io.github.nadfri.nadfriptv.core.ui.SheetFacts
import io.github.nadfri.nadfriptv.core.ui.SheetPlot
import io.github.nadfri.nadfriptv.core.ui.SheetPlotPlaceholder
import io.github.nadfri.nadfriptv.core.ui.SheetTitle
import io.github.nadfri.nadfriptv.core.ui.SheetTopLine
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerActions
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerButton
import io.github.nadfri.nadfriptv.feature.movies.R
import kotlinx.coroutines.launch
import io.github.nadfri.nadfriptv.core.ui.R as CoreUiR

@Immutable
data class MovieSheetActions(
    /** Plays the movie; true starts from the beginning instead of where the user stopped. */
    val onPlay: (fromStart: Boolean) -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onOpenMovie: (id: Long) -> Unit = {},
    val onTrailer: (youtubeId: String) -> Unit = {},
    /** « ▶ ExoPlayer »: picks the player the sheet plays with, without playing. */
    val player: PlayerPickerActions = PlayerPickerActions(),
)

/**
 * Fiche film (SPEC-UX screen 07), without state: the backdrop, what the movie is, where the user
 * stopped, the actions, then « Dans la même veine ». The page scrolls down only.
 */
@Composable
fun MovieSheetScreen(
    state: MovieSheetUiState,
    actions: MovieSheetActions,
    modifier: Modifier = Modifier,
) {
    val playFocus = remember { FocusRequester() }
    Box(modifier.fillMaxSize()) {
        NpSheetBackdrop(state.backdropUrl)
        Page(state, actions, playFocus)
    }
    val ready = !state.loading && !state.missing
    LaunchedEffect(ready) { if (ready) playFocus.requestFocus() }
}

/**
 * The whole page, which scrolls down only: what the movie is and its buttons, then « Dans la même
 * veine » in the room left on screen.
 */
@Composable
private fun Page(
    state: MovieSheetUiState,
    actions: MovieSheetActions,
    playFocus: FocusRequester,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val ready = !state.loading && !state.missing
    BoxWithConstraints(Modifier.fillMaxSize()) {
        FillBelow(
            viewport = maxHeight - NpDimens.SafeVertical * 2,
            spacing = NpDimens.SpaceL,
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = NpDimens.SafeHorizontal, vertical = NpDimens.SafeVertical),
            top = {
                // Back on « Retour », the page returns to its very top, as it opened.
                val back = Modifier.onFocusChanged { if (it.isFocused) scope.launch { scroll.animateScrollTo(0) } }
                Top(state, actions, playFocus, back)
            },
            below = { height, width -> if (ready) Similar(state.similar, actions.onOpenMovie, height, width) },
        )
    }
}

/** What the movie is and its buttons; [modifier] goes to « Retour ». */
@Composable
private fun Top(
    state: MovieSheetUiState,
    actions: MovieSheetActions,
    playFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        val known = !state.loading && !state.missing
        SheetTopLine(if (known) movieKind(state) else null, modifier)
        if (state.missing) {
            Text(stringResource(R.string.movie_sheet_missing), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        // Until the film is read, nothing: an empty heart and blank facts would be false.
        if (state.loading) return@Column
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
                SheetDetailsColumn(NpDimens.SpaceS) { Identity(state) }
                state.resume?.let { Stopped(it) }
                Actions(state, actions, playFocus)
            }
            NpRemoteImage(state.posterUrl, PosterWidth, PosterHeight, Modifier.clip(NpDimens.CardShape))
        }
    }
}

@Composable
private fun movieKind(state: MovieSheetUiState): String =
    listOfNotNull(stringResource(R.string.movie_sheet_kind), state.genre).joinToString(" · ")

@Composable
private fun Identity(state: MovieSheetUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
        SheetTitle(state.title, large = true)
        SheetFacts(
            listOfNotNull(state.year?.toString(), state.durationMs?.let { durationText(it) }),
            state.rating,
            state.badges,
        )
    }
    when {
        state.plot != null -> SheetPlot(state.plot, PLOT_LINES, state.title) { Credits(state) }
        state.detailsLoading -> {
            SheetPlotPlaceholder(PLOT_LINES)
            Credits(state)
        }
        else -> Credits(state)
    }
}

@Composable
private fun Credits(state: MovieSheetUiState) {
    if (state.detailsLoading) SheetCreditsPlaceholder()
    SheetCredits(
        listOfNotNull(
            state.director?.let { stringResource(R.string.movie_sheet_director) to it },
            state.cast?.let { stringResource(R.string.movie_sheet_cast) to it },
        ),
    )
}

@Composable
private fun Stopped(resume: MovieResume) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM), verticalAlignment = Alignment.CenterVertically) {
        NpProgressBar(resume.progress, Modifier.width(ProgressWidth))
        val remaining = resume.remainingMs
        Text(
            if (remaining == null) {
                stringResource(R.string.movie_sheet_stopped_at, clockText(resume.positionMs))
            } else {
                stringResource(R.string.movie_sheet_stopped, clockText(resume.positionMs), durationText(remaining))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = NpTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun Actions(
    state: MovieSheetUiState,
    actions: MovieSheetActions,
    playFocus: FocusRequester,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        val resumable = state.resume != null
        NpButton(
            stringResource(if (resumable) R.string.movie_sheet_resume else R.string.movie_sheet_play),
            onClick = { actions.onPlay(false) },
            modifier = Modifier.focusRequester(playFocus),
            icon = NpIcons.Play,
        )
        if (resumable) NpButton(stringResource(R.string.movie_sheet_from_start), onClick = { actions.onPlay(true) })
        state.trailerId?.let { id ->
            NpButton(stringResource(CoreUiR.string.sheet_trailer), onClick = { actions.onTrailer(id) })
        }
        FavoriteButton(state.favorite, actions.onToggleFavorite)
        PlayerPickerButton(state.player, actions.player)
    }
}

private const val PLOT_LINES = 3
private val PosterWidth = 150.dp
private val PosterHeight = 225.dp
private val ProgressWidth = 180.dp

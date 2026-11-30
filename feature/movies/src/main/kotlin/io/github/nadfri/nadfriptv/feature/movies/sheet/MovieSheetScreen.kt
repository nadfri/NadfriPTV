package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.FavoriteButton
import io.github.nadfri.nadfriptv.core.ui.SheetBackdrop
import io.github.nadfri.nadfriptv.core.ui.SheetFacts
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.feature.movies.R

@Immutable
data class MovieSheetActions(
    /** Plays the movie; true starts from the beginning instead of where the user stopped. */
    val onPlay: (fromStart: Boolean) -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onOpenMovie: (id: Long) -> Unit = {},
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
        SheetBackdrop(state.backdropUrl)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NpDimens.SafeHorizontal, vertical = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        ) {
            if (state.missing) {
                Text(stringResource(R.string.movie_sheet_missing), style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
                    Identity(state)
                    Credits(state)
                    state.resume?.let { Stopped(it) }
                    Actions(state, actions, playFocus)
                }
                NpRemoteImage(state.posterUrl, PosterWidth, PosterHeight)
            }
            Similar(state, actions.onOpenMovie)
        }
    }
    val ready = !state.loading && !state.missing
    LaunchedEffect(ready) { if (ready) playFocus.requestFocus() }
}

@Composable
private fun Identity(state: MovieSheetUiState) {
    val colors = NpTheme.colors
    Text(
        listOfNotNull(stringResource(R.string.movie_sheet_kind), state.genre).joinToString(" · "),
        style = MaterialTheme.typography.labelLarge,
        color = colors.accent,
    )
    Text(state.title, style = MaterialTheme.typography.displaySmall, color = colors.textPrimary, maxLines = 2)
    SheetFacts(listOfNotNull(state.year?.toString(), state.durationMs?.let { durationText(it) }), state.rating)
    state.plot?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            maxLines = PLOT_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Credits(state: MovieSheetUiState) {
    state.director?.let { Credit(stringResource(R.string.movie_sheet_director), it) }
    state.cast?.let { Credit(stringResource(R.string.movie_sheet_cast), it) }
}

@Composable
private fun Credit(
    label: String,
    names: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NpTheme.colors.textTertiary)
        Text(names, style = MaterialTheme.typography.bodyMedium, color = NpTheme.colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun Stopped(resume: MovieResume) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM), verticalAlignment = Alignment.CenterVertically) {
        NpProgressBar(resume.progress, Modifier.width(ProgressWidth))
        Text(
            stringResource(
                R.string.movie_sheet_stopped,
                clockText(resume.positionMs),
                durationText(resume.remainingMs),
            ),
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
            style = NpButtonStyle.Primary,
            icon = NpIcons.Play,
        )
        if (resumable) NpButton(stringResource(R.string.movie_sheet_from_start), onClick = { actions.onPlay(true) })
        FavoriteButton(state.favorite, actions.onToggleFavorite)
    }
}

@Composable
private fun Similar(
    state: MovieSheetUiState,
    onOpen: (Long) -> Unit,
) {
    if (state.similar.isEmpty()) return
    val ratings = rememberNpRatingFormat()
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        Text(
            stringResource(R.string.movie_sheet_similar),
            style = MaterialTheme.typography.headlineSmall,
            color = NpTheme.colors.textPrimary,
        )
        // Five at most: they fit the width, nothing scrolls sideways.
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
            state.similar.forEach { poster ->
                NpCard(
                    title = poster.title,
                    onClick = { onOpen(poster.id) },
                    subtitle = poster.year?.toString(),
                    rating = poster.rating?.let(ratings::format),
                    poster = { NpRemoteImage(poster.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
                )
            }
        }
    }
}

private const val PLOT_LINES = 4
private val PosterWidth = 150.dp
private val PosterHeight = 225.dp
private val ProgressWidth = 160.dp

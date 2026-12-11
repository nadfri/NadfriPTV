package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCategoryRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSheetBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.ui.FavoriteButton
import io.github.nadfri.nadfriptv.core.ui.SheetCredits
import io.github.nadfri.nadfriptv.core.ui.SheetCreditsPlaceholder
import io.github.nadfri.nadfriptv.core.ui.SheetDetailsColumn
import io.github.nadfri.nadfriptv.core.ui.SheetFacts
import io.github.nadfri.nadfriptv.core.ui.SheetPlot
import io.github.nadfri.nadfriptv.core.ui.SheetPlotPlaceholder
import io.github.nadfri.nadfriptv.core.ui.SheetTitle
import io.github.nadfri.nadfriptv.core.ui.SheetTopLine
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerActions
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerButton
import io.github.nadfri.nadfriptv.feature.series.R
import io.github.nadfri.nadfriptv.core.ui.R as CoreUiR

@Immutable
data class SeriesSheetActions(
    /** Plays an episode; true starts it from the beginning instead of where the user stopped. */
    val onPlay: (episodeId: Long, start: PlayStart) -> Unit = { _, _ -> },
    val onSelectSeason: (Int) -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onTrailer: (youtubeId: String) -> Unit = {},
    /** « ▶ ExoPlayer »: picks the player the sheet plays with, without playing. */
    val player: PlayerPickerActions = PlayerPickerActions(),
)

/**
 * Fiche série (SPEC-UX screen 08), without state: what the series is and the main button on top;
 * below, the seasons on the left and the episodes of the selected one, both in vertical lists.
 */
@Composable
fun SeriesSheetScreen(
    state: SeriesSheetUiState,
    actions: SeriesSheetActions,
    modifier: Modifier = Modifier,
) {
    val playFocus = remember { FocusRequester() }
    Box(modifier.fillMaxSize()) {
        NpSheetBackdrop(state.backdropUrl)
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = NpDimens.SafeHorizontal, vertical = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            SheetTopLine(if (state.loading || state.missing) null else seriesKind(state))
            if (state.missing) {
                Text(stringResource(R.string.series_sheet_missing), style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            // Until the series is read, nothing: an empty heart and « no episode » would be false.
            if (state.loading) return@Column
            Identity(state)
            Actions(state, actions, playFocus)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
                Seasons(state, actions.onSelectSeason)
                Episodes(state, actions.onPlay, Modifier.weight(1f))
            }
        }
    }
    val ready = !state.loading && !state.missing
    // Episodes often arrive just after the sheet: the main button then takes the focus back.
    val playable = state.play != null
    LaunchedEffect(ready, playable) { if (ready) playFocus.requestFocus() }
}

@Composable
private fun Identity(state: SeriesSheetUiState) {
    SheetDetailsColumn(NpDimens.SpaceS) {
        SheetTitle(state.title, large = false)
        val seasons =
            state.seasons.size.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.series_sheet_seasons, it, it)
            }
        val episodeCount = state.seasons.sumOf { it.episodeCount }
        val episodes =
            episodeCount.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.series_sheet_episodes, it, it)
            }
        SheetFacts(listOfNotNull(state.year?.toString(), seasons), state.rating, state.badges, episodes)
        when {
            state.plot != null -> SheetPlot(state.plot, PLOT_LINES, state.title) { Credits(state) }
            state.detailsLoading -> {
                SheetPlotPlaceholder(PLOT_LINES)
                Credits(state)
            }
            else -> Credits(state)
        }
    }
}

@Composable
private fun seriesKind(state: SeriesSheetUiState): String =
    listOfNotNull(stringResource(R.string.series_sheet_kind), state.genre).joinToString(" · ")

@Composable
private fun Credits(state: SeriesSheetUiState) {
    if (state.detailsLoading) SheetCreditsPlaceholder()
    SheetCredits(
        listOfNotNull(
            state.director?.let { stringResource(R.string.series_sheet_director) to it },
            state.cast?.let { stringResource(R.string.series_sheet_cast) to it },
        ),
    )
}

@Composable
private fun Actions(
    state: SeriesSheetUiState,
    actions: SeriesSheetActions,
    playFocus: FocusRequester,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        // Without episodes there is nothing to play: the list button takes the focus.
        val play = state.play
        if (play != null) {
            NpButton(
                playLabel(play),
                onClick = { actions.onPlay(play.episodeId, PlayStart.RESUME) },
                // As wide as the seasons column below it, so the two line up.
                modifier = Modifier.focusRequester(playFocus).widthIn(min = SeasonWidth),
                icon = NpIcons.Play,
            )
        }
        if (play != null && play.resumable) {
            NpButton(
                stringResource(R.string.series_sheet_from_start),
                onClick = { actions.onPlay(play.episodeId, PlayStart.BEGINNING) },
            )
        }
        state.trailerId?.let { id ->
            NpButton(stringResource(CoreUiR.string.sheet_trailer), onClick = { actions.onTrailer(id) })
        }
        FavoriteButton(
            state.favorite,
            actions.onToggleFavorite,
            if (play == null) Modifier.focusRequester(playFocus) else Modifier,
        )
        if (play != null) PlayerPickerButton(state.player, actions.player)
        newEpisodesText(state.newEpisodes)?.let { NpPill(it, Modifier.align(Alignment.CenterVertically)) }
    }
}

@Composable
private fun playLabel(play: SeriesPlay): String =
    when {
        play.resumable -> stringResource(R.string.series_sheet_resume_episode, play.season, play.number)
        play.started -> stringResource(R.string.series_sheet_watch_episode, play.season, play.number)
        else -> stringResource(R.string.series_sheet_watch)
    }

@Composable
private fun Seasons(
    state: SeriesSheetUiState,
    onSelect: (Int) -> Unit,
) {
    val numbers = rememberNpNumberFormat()
    LazyColumn(
        Modifier.width(SeasonWidth).fillMaxHeight().npFocusRoom(),
        contentPadding = npFocusRoomPadding(bottom = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) {
        items(state.seasons, key = { it.number }, contentType = { "season" }) { season ->
            NpCategoryRow(
                seasonName(season.number),
                selected = season.number == state.selectedSeason,
                onClick = { onSelect(season.number) },
                count = stringResource(R.string.series_sheet_season_count, numbers.format(season.episodeCount)),
                countPill = true,
                dot = stringResource(R.string.series_sheet_season_new).takeIf { season.hasNew },
            )
        }
    }
}

@Composable
internal fun seasonName(number: Int): String =
    if (number ==
        0
    ) {
        stringResource(R.string.series_sheet_specials)
    } else {
        stringResource(R.string.series_sheet_season, number)
    }

private const val PLOT_LINES = 3
private val SeasonWidth = 140.dp

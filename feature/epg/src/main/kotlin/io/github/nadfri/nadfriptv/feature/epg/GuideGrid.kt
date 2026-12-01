package io.github.nadfri.nadfriptv.feature.epg

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpAiring
import io.github.nadfri.nadfriptv.core.designsystem.component.NpGuideCell
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpClockFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import java.util.Date

/** The time ruler and one row per channel; programmes are placed by time, with the « now » line over them. */
@Composable
internal fun GuideGrid(
    state: GuideUiState,
    actions: GuideActions,
    categoryFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val firstFocus = remember { FocusRequester() }
    val lineColor = NpTheme.colors.accent
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val timeline = maxWidth - ChannelWidth - Gap
        Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
            TimeRuler(state, timeline)
            if (!state.loading && state.rows.isEmpty()) {
                Text(
                    stringResource(R.string.guide_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NpTheme.colors.textTertiary,
                )
            }
            LazyColumn(
                modifier = Modifier.nowLine(state.nowLine, timeline, lineColor).focusRestorer(),
                verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            ) {
                itemsIndexed(state.rows, key = { _, row -> row.key }, contentType = { _, _ -> "row" }) { index, row ->
                    ChannelRow(
                        row,
                        state,
                        timeline,
                        actions,
                        GridFocus(firstFocus.takeIf { index == 0 }, categoryFocus),
                    )
                }
            }
        }
    }
    LandFocus(state.rows.isNotEmpty(), state.loading, firstFocus, categoryFocus)
}

/**
 * Lands on the first cell, a programme or « Pas de programme »; with no channel at all, on the
 * category rather than the rail.
 */
@Composable
private fun LandFocus(
    hasRows: Boolean,
    loading: Boolean,
    firstCell: FocusRequester,
    category: FocusRequester,
) {
    LaunchedEffect(hasRows, loading) {
        when {
            hasRows -> firstCell.requestFocus()
            !loading -> category.requestFocus()
        }
    }
}

/** The « now » line across the rows, drawn over them; read at draw time only. */
private fun Modifier.nowLine(
    fraction: Float?,
    timeline: Dp,
    color: Color,
): Modifier =
    drawWithContent {
        drawContent()
        if (fraction != null) {
            val x = (ChannelWidth + Gap).toPx() + fraction * timeline.toPx()
            drawLine(color, Offset(x, 0f), Offset(x, size.height), NowLineWidth.toPx())
        }
    }

@Composable
private fun TimeRuler(
    state: GuideUiState,
    timeline: Dp,
) {
    val clock = rememberNpClockFormat()
    val window = state.window
    Box(Modifier.fillMaxWidth().height(RulerHeight)) {
        window.ticks.forEach { tick ->
            val left = ChannelWidth + Gap + timeline * ((tick - window.start).toFloat() / window.span)
            Text(
                clock.format(Date(tick)),
                modifier = Modifier.offset(x = left),
                style = MaterialTheme.typography.labelMedium,
                color = NpTheme.colors.textTertiary,
            )
        }
    }
}

@Composable
private fun ChannelRow(
    row: GuideRow,
    state: GuideUiState,
    timeline: Dp,
    actions: GuideActions,
    focus: GridFocus,
) {
    Row(Modifier.height(NpDimens.ChannelRowHeight), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        Box(Modifier.width(ChannelWidth).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Text(
                row.name,
                style = MaterialTheme.typography.titleSmall,
                color = NpTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.width(timeline).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            if (row.programs.isEmpty()) NoProgrammeCell(row, state, timeline, actions, focus)
            row.programs.forEachIndexed { index, program ->
                ProgramCell(
                    row,
                    program,
                    state,
                    timeline,
                    actions,
                    edges =
                        Edges(
                            index == 0,
                            index == row.programs.lastIndex,
                        ),
                    focus,
                )
            }
        }
    }
}

private data class Edges(val first: Boolean, val last: Boolean)

/** Where the screen lands ([first], on the first row only) and where ◀ goes once time cannot go back. */
private data class GridFocus(val first: FocusRequester?, val categories: FocusRequester)

@Composable
private fun ProgramCell(
    row: GuideRow,
    program: GuideProgram,
    state: GuideUiState,
    timeline: Dp,
    actions: GuideActions,
    edges: Edges,
    focus: GridFocus,
) {
    val clock = rememberNpClockFormat()
    val airing =
        when {
            program.endAt <= state.now -> NpAiring.Past
            program.startAt <= state.now -> NpAiring.Live
            else -> NpAiring.Upcoming
        }
    NpGuideCell(
        title = program.title,
        time =
            stringResource(
                R.string.guide_time_range,
                clock.format(Date(program.startAt)),
                clock.format(Date(program.endAt)),
            ),
        airing = airing,
        onClick = { actions.onPlay(row.channelId) },
        modifier =
            Modifier
                .offset(x = timeline * program.left)
                .width((timeline * program.width - CellGap).coerceAtLeast(MinCellWidth))
                .gridCell(program.key, edges, state, actions, focus),
    )
}

/**
 * A channel without guide data still gets a cell across the whole row, so it can be reached and
 * started like the others. Its key matches no programme: the panel above shows nothing stale.
 */
@Composable
private fun NoProgrammeCell(
    row: GuideRow,
    state: GuideUiState,
    timeline: Dp,
    actions: GuideActions,
    focus: GridFocus,
) {
    NpGuideCell(
        title = stringResource(R.string.guide_no_programme),
        time = "",
        airing = NpAiring.Past,
        onClick = { actions.onPlay(row.channelId) },
        modifier =
            Modifier
                .width(timeline - CellGap)
                .gridCell("${row.key}$NO_PROGRAMME", Edges(first = true, last = true), state, actions, focus),
    )
}

/** Focus wiring shared by every cell: landing, ◀ out to the categories, the panel, the time edges. */
private fun Modifier.gridCell(
    key: String,
    edges: Edges,
    state: GuideUiState,
    actions: GuideActions,
    focus: GridFocus,
): Modifier =
    then(if (focus.first != null && edges.first) Modifier.focusRequester(focus.first) else Modifier)
        .focusProperties { if (edges.first) left = focus.categories }
        .onFocusChanged { if (it.isFocused) actions.onFocusProgram(key) }
        .timeEdges(edges, state, actions.onShift)

/** ◀ on the first programme of a row goes back in time, ▶ on the last one forward, while the window can move. */
private fun Modifier.timeEdges(
    edges: Edges,
    state: GuideUiState,
    onShift: (Int) -> Unit,
): Modifier =
    onPreviewKeyEvent { event ->
        val step =
            when {
                event.type != KeyEventType.KeyDown -> 0
                event.key == Key.DirectionLeft && edges.first && state.canGoBack -> -1
                event.key == Key.DirectionRight && edges.last && state.canGoForward -> 1
                else -> 0
            }
        if (step != 0) onShift(step)
        step != 0
    }

private val ChannelWidth = 112.dp
private val Gap = 8.dp
private val CellGap = 4.dp
private val MinCellWidth = 12.dp
private val RulerHeight = 18.dp
private val NowLineWidth = 2.dp
private const val NO_PROGRAMME = "@none"

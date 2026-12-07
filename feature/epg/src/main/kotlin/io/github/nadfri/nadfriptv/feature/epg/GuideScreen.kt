package io.github.nadfri.nadfriptv.feature.epg

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCategoryRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPillStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpClockFormat
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpDayFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import java.util.Date
import java.util.TimeZone

/** Actions of the Guide TV screen. */
@Immutable
data class GuideActions(
    val onSelectCategory: (String) -> Unit = {},
    val onFocusProgram: (String) -> Unit = {},
    val onShift: (Int) -> Unit = {},
    val onSelectDay: (Int) -> Unit = {},
    val onPlay: (channelId: Long) -> Unit = {},
)

/**
 * Guide TV (SPEC-UX screen 05), without state: categories on the left; on the right, the focused
 * programme, the day tabs and the grid. The grid is the app's only sideways movement, in time.
 */
@Composable
fun GuideScreen(
    state: GuideUiState,
    actions: GuideActions,
    modifier: Modifier = Modifier,
) {
    val categoryFocus = remember { FocusRequester() }
    Row(
        modifier
            .fillMaxSize()
            .padding(ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        Column(
            Modifier.width(NpDimens.CategoryColumnWidth).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            Text(
                stringResource(R.string.guide_title),
                style = MaterialTheme.typography.headlineLarge,
                color = NpTheme.colors.textPrimary,
            )
            LazyColumn(
                Modifier.npFocusRoom().focusRestorer(),
                contentPadding = npFocusRoomPadding(),
                verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            ) {
                items(state.categories, key = { it.key }, contentType = { "category" }) { category ->
                    val selected = category.key == state.selectedCategory
                    NpCategoryRow(
                        category.name,
                        selected = selected,
                        onClick = { actions.onSelectCategory(category.key) },
                        modifier = if (selected) Modifier.focusRequester(categoryFocus) else Modifier,
                    )
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
            ProgrammeDetails(state)
            DayTabs(state, actions.onSelectDay)
            GuideGrid(state, actions, categoryFocus, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProgrammeDetails(state: GuideUiState) {
    val colors = NpTheme.colors
    Column(Modifier.height(DetailsHeight), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
        val focused = state.focused
        if (focused == null) {
            Text(
                stringResource(R.string.guide_pick),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textTertiary,
            )
            return@Column
        }
        val program = focused.program
        ProgrammeTime(focused, onAir = state.now in program.startAt until program.endAt)
        Text(program.title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary, maxLines = 1)
        program.description?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 2)
        }
    }
}

@Composable
private fun ProgrammeTime(
    focused: FocusedProgram,
    onAir: Boolean,
) {
    val clock = rememberNpClockFormat()
    val program = focused.program
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
        val time =
            stringResource(
                R.string.guide_time_range,
                clock.format(Date(program.startAt)),
                clock.format(Date(program.endAt)),
            )
        Text(
            stringResource(R.string.guide_channel_time, focused.channelName, time),
            style = MaterialTheme.typography.labelMedium,
            color = NpTheme.colors.accent,
        )
        if (onAir) NpPill(stringResource(R.string.guide_on_air), style = NpPillStyle.Live)
    }
}

@Composable
private fun DayTabs(
    state: GuideUiState,
    onSelectDay: (Int) -> Unit,
) {
    val labels =
        listOf(
            stringResource(R.string.guide_today),
            stringResource(R.string.guide_tomorrow),
            stringResource(R.string.guide_in_two_days),
        )
    // The middle of the window names the day: at 00:10 the window starts the day before.
    val middle = state.window.start + state.window.span / 2
    val day = dayIndex(state.now, middle, TimeZone.getDefault()).coerceIn(0, GuideBounds.DAYS - 1)
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL), verticalAlignment = Alignment.CenterVertically) {
        NpTabs(labels, selectedIndex = day, onSelect = onSelectDay)
        Text(
            rememberNpDayFormat().format(Date(middle)),
            style = MaterialTheme.typography.bodyMedium,
            color = NpTheme.colors.textTertiary,
        )
        Text(
            stringResource(R.string.guide_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NpTheme.colors.textTertiary,
        )
    }
}

private val DetailsHeight = 84.dp

/** Little room on the left, next to the rail: the category column takes it. */
private val ScreenPadding =
    PaddingValues(
        start = NpDimens.SpaceS,
        end = NpDimens.SpaceXl,
        top = NpDimens.SafeVertical,
        bottom = NpDimens.SafeVertical,
    )

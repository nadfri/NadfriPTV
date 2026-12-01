package io.github.nadfri.nadfriptv.feature.epg

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.browse.ChannelChoice
import io.github.nadfri.nadfriptv.core.domain.browse.LiveSelection
import io.github.nadfri.nadfriptv.core.domain.guide.GuideWindow
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import java.util.TimeZone

@Immutable
data class GuideCategory(val key: String, val name: String)

/** A programme placed in the window: [left] and [width] are fractions of the timeline. */
@Immutable
data class GuideProgram(
    val key: String,
    val title: String,
    val description: String?,
    val startAt: Long,
    val endAt: Long,
    val left: Float,
    val width: Float,
)

@Immutable
data class GuideRow(
    val key: String,
    val channelId: Long,
    val name: String,
    val logoUrl: String?,
    val programs: List<GuideProgram>,
)

@Immutable
data class FocusedProgram(val channelName: String, val program: GuideProgram)

@Immutable
data class GuideUiState(
    val loading: Boolean = true,
    val categories: List<GuideCategory> = emptyList(),
    val selectedCategory: String? = null,
    val window: GuideWindow = GuideWindow(0, GuideWindow.DEFAULT_SPAN_MS),
    val now: Long = 0,
    /** Where the « now » line goes, as a fraction of the timeline; null outside the window. */
    val nowLine: Float? = null,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val rows: List<GuideRow> = emptyList(),
    val focused: FocusedProgram? = null,
)

/** How far the window may move from the default one, in half hours: what the guide sync keeps. */
internal object GuideBounds {
    /** Never before the default window, which already shows the last half hour: Left then reaches the categories. */
    const val MIN_OFFSET = 0

    /** Half hours in a day, for the day tabs. */
    const val DAY_STEPS = 48

    /** Day tabs: today, tomorrow, the day after. */
    const val DAYS = 3

    /** The window never ends past the three days the sync keeps. */
    const val MAX_OFFSET = DAYS * DAY_STEPS - 6

    fun clamp(offset: Int) = offset.coerceIn(MIN_OFFSET, MAX_OFFSET)
}

/** Calendar days between [now] and [at] in [zone]: 0 today, 1 tomorrow… */
internal fun dayIndex(now: Long, at: Long, zone: TimeZone): Int = (localDay(at, zone) - localDay(now, zone)).toInt()

private fun localDay(time: Long, zone: TimeZone): Long = Math.floorDiv(time + zone.getOffset(time), DAY_MS)

private const val DAY_MS = 86_400_000L

/** The grid without the focus: [focusing] then names the focused programme. */
internal fun guideUiStateOf(
    selection: LiveSelection,
    window: GuideWindow,
    offset: Int,
    programs: List<EpgProgram>,
    now: Long,
): GuideUiState {
    val byChannel = programs.groupBy { it.epgChannelId }
    val rows = selection.channels.map { it.toRow(byChannel[it.channel.epgChannelId].orEmpty(), window) }
    return GuideUiState(
        loading = selection.loading,
        categories = selection.categories.map { GuideCategory(it.key, it.name) },
        selectedCategory = selection.selected?.key,
        window = window,
        now = now,
        nowLine = window.nowLine(now),
        canGoBack = offset > GuideBounds.MIN_OFFSET,
        canGoForward = offset < GuideBounds.MAX_OFFSET,
        rows = rows,
    )
}

/** The focused programme under the grid; the rows themselves are kept as they are. */
internal fun GuideUiState.focusing(focusedKey: String?): GuideUiState =
    copy(
        focused =
            rows.firstNotNullOfOrNull { row ->
                row.programs.firstOrNull { it.key == focusedKey }?.let { FocusedProgram(row.name, it) }
            },
    )

private fun ChannelChoice.toRow(programs: List<EpgProgram>, window: GuideWindow) =
    GuideRow(
        key = key,
        channelId = channel.id,
        name = name,
        logoUrl = channel.logoUrl,
        programs =
            programs.sortedBy { it.startAt }.mapNotNull { program ->
                window.placement(program)?.let {
                    GuideProgram(
                        "$key@${program.startAt}",
                        program.title,
                        program.description,
                        program.startAt,
                        program.endAt,
                        it.left,
                        it.width,
                    )
                }
            },
    )

package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.focus.npHiddenWhenCut
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpLineHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.npPosterWidth
import io.github.nadfri.nadfriptv.core.ui.PosterItem
import io.github.nadfri.nadfriptv.core.ui.rememberCardMarks
import io.github.nadfri.nadfriptv.feature.movies.R

/**
 * The page of the sheet: [top] as high as it needs, then [below] told the height left on a screen
 * [viewport] high (less [spacing]) and the width, so « Dans la même veine » takes posters that fit there.
 */
@Composable
internal fun FillBelow(
    viewport: Dp,
    spacing: Dp,
    top: @Composable () -> Unit,
    below: @Composable (height: Dp, width: Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val tops = subcompose(Slot.Top, top).map { it.measure(loose) }
        val topHeight = tops.sumOf { it.height }
        val gap = spacing.roundToPx()
        val left = (viewport.roundToPx() - topHeight - gap).coerceAtLeast(0)
        val bottoms =
            subcompose(Slot.Below) { below(left.toDp(), constraints.maxWidth.toDp()) }.map { it.measure(loose) }
        val belowHeight = bottoms.sumOf { it.height }
        layout(constraints.maxWidth, topHeight + if (belowHeight > 0) gap + belowHeight else 0) {
            var y = 0
            tops.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
            y += gap
            bottoms.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

private enum class Slot { Top, Below }

/**
 * « Dans la même veine »: [SIMILAR_COLUMNS] cards across the [width], their posters as high as the
 * [height] left lets them be whole. When even small ones would not fit, they keep the width's size,
 * stay hidden while cut, and come whole once the page scrolls down to them.
 */
@Composable
internal fun Similar(
    similar: List<PosterItem>,
    onOpen: (Long) -> Unit,
    height: Dp,
    width: Dp,
) {
    if (similar.isEmpty()) return
    val poster = rememberSimilarPoster(height, width)
    Column(verticalArrangement = Arrangement.spacedBy(TitleGap)) {
        Text(
            stringResource(R.string.movie_sheet_similar),
            style = MaterialTheme.typography.headlineSmall,
            color = NpTheme.colors.textPrimary,
        )
        CompositionLocalProvider(LocalNpPosterHeight provides poster) {
            Row(Modifier.npHiddenWhenCut(), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                similar.forEach { item ->
                    val marks = rememberCardMarks(item.rating, item.marks)
                    NpCard(
                        title = item.title,
                        onClick = { onOpen(item.id) },
                        subtitle = item.year?.toString(),
                        rating = marks.rating,
                        qualities = marks.qualities,
                        tags = marks.tags,
                        poster = { NpRemoteImage(item.posterUrl, npPosterWidth(poster), poster) },
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberSimilarPoster(
    height: Dp,
    width: Dp,
): Dp {
    val density = LocalDensity.current
    val texts = rememberNpCardTextsHeight()
    val title = rememberNpLineHeight(MaterialTheme.typography.headlineSmall)
    return remember(height, width, texts, title, density) {
        with(density) {
            val card = (width - CardGap * (SIMILAR_COLUMNS - 1)) / SIMILAR_COLUMNS
            val byWidth = minOf(NpDimens.PosterHeight * (card / NpDimens.PosterWidth), NpDimens.PosterHeight)
            val byHeight = height - title.toDp() - TitleGap - texts.toDp()
            if (byHeight < MinPoster) byWidth else minOf(byWidth, byHeight)
        }
    }
}

/** Cards side by side, as on Home: no more, nothing scrolls sideways. */
internal const val SIMILAR_COLUMNS = 7

private val CardGap = NpDimens.SpaceL
private val TitleGap = NpDimens.SpaceM

/** Below this, posters are too small to read: they keep their size and wait below the fold. */
private val MinPoster = 105.dp

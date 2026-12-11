package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMoreCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText
import io.github.nadfri.nadfriptv.core.ui.newTitleText
import io.github.nadfri.nadfriptv.core.ui.rememberCardMarks

@Composable
internal fun NewEpisodesRow(
    cards: List<NewEpisodesCard>,
    actions: HomeCardActions,
    focus: FocusRequester?,
) {
    SectionCards {
        cards.forEachIndexed { index, card ->
            val marks = rememberCardMarks(card.rating, card.marks)
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(HomeTarget.Series(card.seriesId)) },
                modifier = Modifier.firstFocus(focus, index).npBackdropSource(actions.backdrop, card.posterUrl),
                subtitle = stringResource(R.string.home_new_episode_next, card.nextSeason, card.nextNumber),
                newEpisodes = newEpisodesText(card.badge),
                rating = marks.rating,
                qualities = marks.qualities,
                tags = marks.tags,
                poster = { NpRemoteImage(card.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
            )
        }
    }
}

@Composable
internal fun PosterRow(
    row: TitleRow,
    actions: HomeCardActions,
    focus: FocusRequester?,
) {
    SectionCards {
        row.cards.forEachIndexed { index, card ->
            val marks = rememberCardMarks(card.rating, card.marks)
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(card.target) },
                modifier = Modifier.firstFocus(focus, index).npBackdropSource(actions.backdrop, card.posterUrl),
                badge = newTitleText(card.isNew),
                newEpisodes = newEpisodesText(card.newEpisodes),
                rating = marks.rating,
                qualities = marks.qualities,
                tags = marks.tags,
                poster = { NpRemoteImage(card.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
            )
        }
        NpMoreCard(
            stringResource(R.string.home_see_all),
            onClick = { actions.onSeeAll(row.ranking, row.type) },
            posters = row.next,
            caption = seeAllCount(row),
        )
    }
}

/** « 128 films »: how many titles « Voir tout » lists; nothing while the count is not known. */
@Composable
private fun seeAllCount(row: TitleRow): String? {
    if (row.total <= 0) return null
    val numbers = rememberNpNumberFormat()
    val plural = if (row.type == ContentType.SERIES) R.plurals.home_see_all_series else R.plurals.home_see_all_movies
    return pluralStringResource(plural, row.total, numbers.format(row.total))
}

/** The title of a row of cards, an item of its own, shown only with its cards (see `addSection`). */
@Composable
internal fun SectionTitle(
    title: String,
    hint: String? = null,
) {
    Row(
        Modifier.padding(top = SectionSpacing - SectionTitleGap),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = NpTheme.colors.textPrimary)
        hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NpTheme.colors.textTertiary) }
    }
}

@Composable
internal fun TitleRowTitle(row: TitleRow) = SectionTitle(stringResource(row.title))

@Composable
internal fun SectionCards(cards: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) { cards() }
}

/** Between two cards of a row. */
internal val CardGap = NpDimens.SpaceL

/** The name of a row of titles: the kind of title is in it, since each row has only one. */
private val TitleRow.title
    get() =
        when (ranking) {
            TitleRanking.NEWEST ->
                if (type ==
                    ContentType.SERIES
                ) {
                    R.string.home_newest_series
                } else {
                    R.string.home_newest_movies
                }
            TitleRanking.TOP_RATED ->
                if (type == ContentType.SERIES) R.string.home_top_rated_series else R.string.home_top_rated_movies
        }

package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMoreCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.npRailFocus
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText
import io.github.nadfri.nadfriptv.core.ui.newTitleText

@Composable
internal fun UpdateLine(
    state: HomeUiState,
    onUpdateNow: () -> Unit,
) {
    val text =
        when {
            state.waitingForNetwork -> stringResource(R.string.home_waiting_network)
            state.updating -> stringResource(R.string.home_updating)
            state.updateFailed -> stringResource(R.string.home_update_failed)
            state.lastSyncAt == null -> stringResource(R.string.home_never_updated)
            else -> stringResource(R.string.home_last_update, elapsedText(state.lastSyncAt, state.now))
        }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.updateFailed) NpTheme.colors.live else NpTheme.colors.textTertiary,
        )
        // Kept while updating, OK then does nothing: removed, it took the focus away to the rail.
        NpButton(
            stringResource(R.string.home_update_now),
            onClick = { if (!state.updating) onUpdateNow() },
            icon = NpIcons.Refresh,
        )
    }
}

/** The last thing watched, large, with « Reprendre » and « Depuis le début ». */
@Composable
internal fun ResumeHero(
    card: ResumeCard,
    now: Long,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester? = null,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
        Poster(card.posterUrl, newEpisodesText(card.newEpisodes))
        Column(Modifier.width(HeroTextWidth), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
            Text(
                stringResource(R.string.home_last_watched, elapsedText(card.watchedAt, now)),
                style = MaterialTheme.typography.labelMedium,
                color = NpTheme.colors.accent,
            )
            Text(card.title, style = MaterialTheme.typography.displayMedium, color = NpTheme.colors.textPrimary)
            Text(
                card.episode?.let {
                    stringResource(R.string.home_episode_long, it.season, it.number, it.title)
                } ?: stringResource(R.string.home_movie),
                style = MaterialTheme.typography.bodyLarge,
                color = NpTheme.colors.textSecondary,
            )
            Text(
                stringResource(R.string.home_time_left, durationText(card.remainingMs)),
                style = MaterialTheme.typography.bodyMedium,
                color = NpTheme.colors.textTertiary,
            )
            NpProgressBar(card.progress, Modifier.width(HeroTextWidth))
            val rail = npRailFocus
            Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
                NpButton(
                    stringResource(R.string.home_resume),
                    onClick = { onPlay(card.target, false) },
                    // ◀ goes to the rail, not to the « Continuer à regarder » card below-left.
                    modifier =
                        (if (focus != null) Modifier.focusRequester(focus) else Modifier)
                            .focusProperties { if (rail != null) left = rail },
                    style = NpButtonStyle.Primary,
                    icon = NpIcons.Play,
                )
                NpButton(stringResource(R.string.home_from_start), onClick = { onPlay(card.target, true) })
            }
        }
    }
}

@Composable
private fun Poster(url: String?, badge: String?) {
    Box(
        Modifier
            .size(NpDimens.PosterWidth, NpDimens.PosterHeight)
            .background(NpTheme.colors.surface2, NpDimens.CardShape)
            .clip(NpDimens.CardShape),
    ) {
        NpRemoteImage(url, NpDimens.PosterWidth, NpDimens.PosterHeight)
        badge?.let { NpPill(it, Modifier.align(Alignment.BottomStart).padding(NpDimens.SpaceS)) }
    }
}

@Composable
internal fun ResumeRow(
    cards: List<ResumeCard>,
    actions: HomeCardActions,
) {
    val ratings = rememberNpRatingFormat()
    Section(stringResource(R.string.home_continue_watching), stringResource(R.string.home_continue_watching_hint)) {
        cards.forEach { card ->
            val what =
                card.episode?.let { stringResource(R.string.home_episode_short, it.season, it.number) }
                    ?: stringResource(R.string.home_movie)
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(card.target) },
                modifier = Modifier.npBackdropSource(actions.backdrop, card.posterUrl),
                subtitle = stringResource(R.string.home_card_time_left, what, durationText(card.remainingMs)),
                progress = card.progress,
                newEpisodes = newEpisodesText(card.newEpisodes),
                rating = card.rating?.takeIf { it > 0f }?.let(ratings::format),
                poster = { NpRemoteImage(card.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
            )
        }
    }
}

@Composable
internal fun NewEpisodesRow(
    cards: List<NewEpisodesCard>,
    actions: HomeCardActions,
    focus: FocusRequester?,
) {
    val ratings = rememberNpRatingFormat()
    Section(stringResource(R.string.home_new_episodes), stringResource(R.string.home_new_episodes_hint)) {
        cards.forEachIndexed { index, card ->
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(HomeTarget.Series(card.seriesId)) },
                modifier = Modifier.firstFocus(focus, index).npBackdropSource(actions.backdrop, card.posterUrl),
                subtitle = stringResource(R.string.home_new_episode_next, card.nextSeason, card.nextNumber),
                newEpisodes = newEpisodesText(card.badge),
                rating = card.rating?.let(ratings::format),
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
    val ratings = rememberNpRatingFormat()
    Section(stringResource(row.title)) {
        row.cards.forEachIndexed { index, card ->
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(card.target) },
                modifier = Modifier.firstFocus(focus, index).npBackdropSource(actions.backdrop, card.posterUrl),
                badge = newTitleText(card.isNew),
                newEpisodes = newEpisodesText(card.newEpisodes),
                rating = card.rating?.let(ratings::format),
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

@Composable
private fun Section(
    title: String,
    hint: String? = null,
    cards: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = NpTheme.colors.textPrimary)
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NpTheme.colors.textTertiary) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) { cards() }
    }
}

private val HeroTextWidth = 420.dp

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

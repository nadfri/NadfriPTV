package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.npRailFocus
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.npPosterWidth
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.core.ui.elapsedText
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText
import io.github.nadfri.nadfriptv.core.ui.rememberCardMarks

/**
 * « Continuer à regarder »: the last thing watched, as wide as [HERO_COLUMNS] cards, then the others
 * started, on the same columns as the rows below.
 */
@Composable
internal fun ContinueRow(
    cards: List<ResumeCard>,
    now: Long,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    actions: HomeCardActions,
    focus: FocusRequester?,
) {
    SectionCards {
        val last = cards.first()
        ResumeHero(last, now, onPlay, Modifier.npBackdropSource(actions.backdrop, last.posterUrl), focus)
        cards.drop(1).forEach { card ->
            val what =
                card.episode?.let { stringResource(R.string.home_episode_short, it.season, it.number) }
                    ?: stringResource(R.string.home_movie)
            val marks = rememberCardMarks(card.rating, card.marks)
            NpCard(
                title = card.title,
                onClick = { actions.onOpen(card.target) },
                modifier = Modifier.npBackdropSource(actions.backdrop, card.posterUrl),
                subtitle = stringResource(R.string.home_card_time_left, what, durationText(card.remainingMs)),
                progress = card.progress,
                newEpisodes = newEpisodesText(card.newEpisodes),
                rating = marks.rating,
                qualities = marks.qualities,
                tags = marks.tags,
                poster = { NpRemoteImage(card.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
            )
        }
    }
}

/**
 * The last thing watched, with « Reprendre » and « Depuis le début »: its text spans the height of
 * the poster, from its top edge to the buttons on its bottom edge.
 */
@Composable
private fun ResumeHero(
    card: ResumeCard,
    now: Long,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    modifier: Modifier,
    focus: FocusRequester?,
) {
    val height = LocalNpPosterHeight.current
    val width = npPosterWidth(height)
    Row(
        modifier.width(heroWidth(width)).height(height),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
    ) {
        Poster(card.posterUrl, newEpisodesText(card.newEpisodes), width, height)
        Column(Modifier.weight(1f).height(height), verticalArrangement = Arrangement.SpaceBetween) {
            HeroTexts(card, now)
            NpProgressBar(card.progress, Modifier.fillMaxWidth())
            HeroButtons(card, onPlay, focus)
        }
    }
}

@Composable
private fun HeroTexts(
    card: ResumeCard,
    now: Long,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
        Text(
            stringResource(R.string.home_last_watched, elapsedText(card.watchedAt, now)),
            style = MaterialTheme.typography.labelMedium,
            color = NpTheme.colors.accent,
        )
        Text(
            card.title,
            style = MaterialTheme.typography.headlineMedium,
            color = NpTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            card.episode?.let {
                stringResource(R.string.home_episode_long, it.season, it.number, it.title)
            } ?: stringResource(R.string.home_movie),
            style = MaterialTheme.typography.bodyMedium,
            color = NpTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.home_time_left, durationText(card.remainingMs)),
            style = MaterialTheme.typography.bodySmall,
            color = NpTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun HeroButtons(
    card: ResumeCard,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    focus: FocusRequester?,
) {
    val rail = npRailFocus
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        NpButton(
            stringResource(R.string.home_resume),
            onClick = { onPlay(card.target, false) },
            // ◀ goes to the rail, not to the poster on its left.
            modifier =
                (if (focus != null) Modifier.focusRequester(focus) else Modifier)
                    .focusProperties { if (rail != null) left = rail },
            icon = NpIcons.Play,
        )
        NpButton(stringResource(R.string.home_from_start), onClick = { onPlay(card.target, true) })
    }
}

@Composable
private fun Poster(
    url: String?,
    badge: String?,
    width: Dp,
    height: Dp,
) {
    Box(
        Modifier
            .size(width, height)
            .background(NpTheme.colors.surface2, NpDimens.CardShape)
            .clip(NpDimens.CardShape),
    ) {
        NpRemoteImage(url, NpDimens.PosterWidth, NpDimens.PosterHeight)
        badge?.let { NpPill(it, Modifier.align(Alignment.BottomStart).padding(NpDimens.SpaceS)) }
    }
}

/** [HERO_COLUMNS] cards of [cardWidth] and the gaps between them. */
private fun heroWidth(cardWidth: Dp): Dp = cardWidth * HERO_COLUMNS + CardGap * (HERO_COLUMNS - 1)

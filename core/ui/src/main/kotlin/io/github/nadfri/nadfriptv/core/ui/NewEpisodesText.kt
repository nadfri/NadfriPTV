package io.github.nadfri.nadfriptv.core.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge

/** The words of a followed series' badge (SPEC-UX § 4), such as « 3 nouveaux épisodes ». */
fun NewEpisodesBadge.text(resources: Resources): String =
    when (this) {
        is NewEpisodesBadge.OneEpisode -> resources.getString(R.string.new_episodes_one, episode.number)
        is NewEpisodesBadge.Episodes -> resources.getQuantityString(R.plurals.new_episodes_many, count, count)
        is NewEpisodesBadge.NewSeason -> resources.getString(R.string.new_episodes_season, season)
        is NewEpisodesBadge.NewSeasonAndEpisodes ->
            resources.getQuantityString(R.plurals.new_episodes_season_and, otherEpisodes, season, otherEpisodes)
    }

@Composable
fun newEpisodesText(badge: NewEpisodesBadge?): String? = badge?.text(LocalResources.current)

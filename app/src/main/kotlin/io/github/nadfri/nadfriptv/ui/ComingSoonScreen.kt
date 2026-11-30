package io.github.nadfri.nadfriptv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.navigation.Upcoming

/** Stands in for a screen not built yet, so every rail entry and card leads somewhere. */
@Composable
internal fun ComingSoonScreen(
    place: Upcoming,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(place.title()),
            style = MaterialTheme.typography.displayMedium,
            color = NpTheme.colors.accent,
        )
        Text(
            stringResource(R.string.coming_soon),
            style = MaterialTheme.typography.titleMedium,
            color = NpTheme.colors.textSecondary,
        )
    }
}

private fun Upcoming.title(): Int =
    when (this) {
        Upcoming.SEARCH -> R.string.tab_search
        Upcoming.MOVIES -> R.string.tab_movies
        Upcoming.SERIES -> R.string.tab_series
        Upcoming.MY_LIST -> R.string.tab_my_list
        Upcoming.SETTINGS -> R.string.tab_settings
        Upcoming.DETAILS -> R.string.coming_soon_details
        Upcoming.PLAYER -> R.string.coming_soon_player
    }

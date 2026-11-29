package io.github.nadfri.nadfriptv.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpChannelRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPillStyle
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/** Sample data of the catalog: fake titles, no real content or provider (AGENTS.md). */
private val SamplePosters =
    listOf(
        Poster("Le Grand Départ", "2024 · 1 h 52", badge = null, progress = 0.4f),
        Poster("Les Rivages", "Saison 3", badge = "É5 disponible", progress = null),
        Poster("Nuit Blanche", "2023 · 2 h 05", badge = null, progress = null),
        Poster("Atlas", "Saison 1", badge = "Saison 2 disponible", progress = null),
    )

private val SampleChannels =
    listOf(
        Channel("1", "Chaîne Info", "Le journal de 20 h", 0.7f),
        Channel("2", "Sport 1", "Football : demi-finale", 0.35f),
        Channel("3", "Ciné Club", "Film : Le Grand Départ", 0.1f),
    )

private data class Poster(val title: String, val subtitle: String, val badge: String?, val progress: Float?)

private data class Channel(val number: String, val name: String, val program: String, val progress: Float)

@Composable
internal fun ComponentsColumn(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
    ) {
        item { SectionTitle(stringResource(R.string.catalog_buttons)) }
        item { ButtonsAndPills() }
        item { SectionTitle(stringResource(R.string.catalog_posters)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
                SamplePosters.forEach { p ->
                    NpCard(title = p.title, subtitle = p.subtitle, badge = p.badge, progress = p.progress, onClick = {})
                }
            }
        }
        item { SectionTitle(stringResource(R.string.catalog_channels)) }
        SampleChannels.forEachIndexed { index, c ->
            item(key = c.number) {
                NpChannelRow(
                    name = c.name,
                    number = c.number,
                    program = c.program,
                    progress = c.progress,
                    playing = index == 0,
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun ButtonsAndPills() {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
            NpButton(
                text = stringResource(R.string.catalog_play),
                onClick = {},
                style = NpButtonStyle.Primary,
                icon = NpIcons.Play,
            )
            NpButton(stringResource(R.string.catalog_my_list), onClick = {}, icon = NpIcons.MyList)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
            NpPill(stringResource(R.string.catalog_new_episodes))
            NpPill(stringResource(R.string.catalog_live), style = NpPillStyle.Live)
            NpPill(stringResource(R.string.catalog_quality), style = NpPillStyle.Neutral)
        }
    }
}

package io.github.nadfri.nadfriptv.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavItem
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavigationScaffold
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSwitch
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeId
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings

@Composable
internal fun DesignCatalogScreen(
    settings: NpThemeSettings,
    onThemeChange: (NpThemeId) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
) {
    var selectedNav by remember { mutableStateOf("home") }
    NpNavigationScaffold(
        items = navItems(),
        selectedId = selectedNav,
        onSelect = { selectedNav = it.id },
        appName = stringResource(R.string.app_name),
    ) {
        Row(
            modifier = Modifier.padding(start = NpDimens.SpaceXxl, end = NpDimens.SafeHorizontal),
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXxl),
        ) {
            ThemeColumn(settings, onThemeChange, onHighContrastChange, onReducedMotionChange)
            ComponentsColumn(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ThemeColumn(
    settings: NpThemeSettings,
    onThemeChange: (NpThemeId) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.width(240.dp),
        contentPadding = PaddingValues(vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) {
        item { SectionTitle(stringResource(R.string.catalog_theme)) }
        items(NpThemeId.entries, key = { it.name }) { theme ->
            NpRadioRow(
                label = stringResource(theme.nameRes),
                description = stringResource(theme.moodRes),
                selected = theme == settings.theme,
                onSelect = { onThemeChange(theme) },
            )
        }
        item {
            Column(
                Modifier.padding(top = NpDimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
            ) {
                NpSwitch(stringResource(R.string.catalog_high_contrast), settings.highContrast, onHighContrastChange)
                NpSwitch(
                    label = stringResource(R.string.catalog_reduced_motion),
                    checked = settings.reducedMotion,
                    onCheckedChange = onReducedMotionChange,
                    description = stringResource(R.string.catalog_reduced_motion_desc),
                )
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = NpTheme.colors.textPrimary,
        modifier = Modifier.padding(vertical = NpDimens.SpaceS),
    )
}

@Composable
private fun navItems(): List<NpNavItem> =
    listOf(
        NpNavItem("search", stringResource(R.string.catalog_nav_search), NpIcons.Search),
        NpNavItem("home", stringResource(R.string.catalog_nav_home), NpIcons.Home),
        NpNavItem("live", stringResource(R.string.catalog_nav_live), NpIcons.Live),
        NpNavItem("guide", stringResource(R.string.catalog_nav_guide), NpIcons.Guide),
        NpNavItem("movies", stringResource(R.string.catalog_nav_movies), NpIcons.Movies),
        NpNavItem("series", stringResource(R.string.catalog_nav_series), NpIcons.Series),
        NpNavItem("list", stringResource(R.string.catalog_nav_list), NpIcons.MyList),
        NpNavItem("settings", stringResource(R.string.catalog_nav_settings), NpIcons.Settings),
    )

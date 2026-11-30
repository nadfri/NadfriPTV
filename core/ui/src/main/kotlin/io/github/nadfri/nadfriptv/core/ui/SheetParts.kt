package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * The provider's backdrop behind a sheet, faded towards the text on the left and the bottom so the
 * text stays readable. Nothing when the provider has none.
 */
@Composable
fun SheetBackdrop(url: String?) {
    if (url.isNullOrBlank()) return
    val background = NpTheme.colors.background
    BoxWithConstraints(Modifier.fillMaxSize()) {
        NpRemoteImage(url, maxWidth, maxHeight)
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(0f to background, FADE_END to background.copy(alpha = 0.55f))),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(FADE_START to Color.Transparent, 1f to background)),
        )
    }
}

/** Adds to or removes from « Ma liste ». */
@Composable
fun FavoriteButton(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NpButton(
        stringResource(if (favorite) R.string.sheet_in_list else R.string.sheet_add_to_list),
        onClick = onToggle,
        modifier = modifier,
        icon = if (favorite) NpIcons.Check else NpIcons.MyList,
    )
}

private const val FADE_START = 0.45f
private const val FADE_END = 0.7f

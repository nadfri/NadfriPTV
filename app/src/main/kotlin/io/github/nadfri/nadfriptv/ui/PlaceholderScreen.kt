package io.github.nadfri.nadfriptv.ui

import androidx.compose.foundation.background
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
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** Temporary destination after the first sync; replaced by the Home screen in plan step 6. */
@Composable
internal fun PlaceholderScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().background(NpTheme.colors.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            color = NpTheme.colors.accent,
        )
        Text(
            text = stringResource(R.string.placeholder_tagline),
            style = MaterialTheme.typography.titleMedium,
            color = NpTheme.colors.textSecondary,
        )
    }
}

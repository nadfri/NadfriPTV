package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

/**
 * A poster or a logo from the provider, decoded at its display size and never larger: a 2 000 px
 * poster would cost 15 MB of memory on a TV that has little. Nothing is drawn while it loads or when
 * it fails, so the placeholder behind it stays visible. Decorative: the title sits next to it.
 */
@Composable
fun NpRemoteImage(
    url: String?,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url.isNullOrBlank()) return
    val context = LocalContext.current
    val density = LocalDensity.current
    val request =
        remember(url, width, height, density) {
            with(density) {
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .size(width.roundToPx(), height.roundToPx())
                    .crossfade(false)
                    .build()
            }
        }
    AsyncImage(
        model = request,
        contentDescription = null,
        modifier = modifier.size(width, height),
        contentScale = contentScale,
    )
}

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlinx.coroutines.delay

/** Which poster the backdrop shows: the cards tell it with [npBackdropSource] when they take the focus. */
@Stable
class NpBackdropState {
    var url by mutableStateOf<String?>(null)
}

@Composable
fun rememberNpBackdropState(): NpBackdropState = remember { NpBackdropState() }

/** Makes the backdrop show [url] while this element has the focus. */
fun Modifier.npBackdropSource(
    state: NpBackdropState,
    url: String?,
): Modifier = onFocusChanged { if (it.hasFocus) state.url = url }

/**
 * The poster of the focused title behind a screen, blurred and darkened, so the black does not look
 * empty. No real blur (Android 12+ only, and costly on small boxes): the poster is decoded at
 * [BLUR_WIDTH] × [BLUR_HEIGHT] pixels and stretched, which smooths it for almost no memory. The veil is
 * drawn into that tiny bitmap ([BackdropVeil]), so the screen pays for one opaque image, not two
 * full-screen layers. It only changes once the focus rests [SETTLE_MS] on a title, so a fast scroll
 * loads nothing.
 */
@Composable
fun NpFocusBackdrop(
    state: NpBackdropState,
    modifier: Modifier = Modifier,
) {
    // Read here only: a new focus recomposes the backdrop, never the screen above it.
    val url = state.url
    var shown by remember { mutableStateOf(url) }
    LaunchedEffect(url) {
        delay(SETTLE_MS)
        shown = url
    }
    val reduced = NpTheme.motion.reduced
    val background = NpTheme.colors.background.toArgb()
    // No poster: nothing is drawn, the app background shows through.
    Crossfade(shown, modifier.fillMaxSize(), if (reduced) snap() else tween(FADE_MS), label = "npFocusBackdrop") {
        if (!it.isNullOrBlank()) BlurredPoster(it, background)
    }
}

@Composable
private fun BlurredPoster(
    url: String,
    background: Int,
) {
    val context = LocalContext.current
    val request =
        remember(url, background) {
            ImageRequest
                .Builder(context)
                .data(url)
                .size(BLUR_WIDTH, BLUR_HEIGHT)
                .transformations(BackdropVeil(background, VEIL_START, VEIL_END))
                .crossfade(false)
                .build()
        }
    AsyncImage(
        model = request,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.Low,
    )
}

private const val SETTLE_MS = 300L
private const val FADE_MS = 300
private const val BLUR_WIDTH = 24
private const val BLUR_HEIGHT = 36
private const val VEIL_START = 0.9f
private const val VEIL_END = 0.7f

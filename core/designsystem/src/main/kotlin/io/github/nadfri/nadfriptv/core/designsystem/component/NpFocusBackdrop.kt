package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Which poster the backdrop shows: the cards tell it with [npBackdropSource] when they take the focus. */
@Stable
class NpBackdropState internal constructor(
    /** Drawn by [NpBackdropHost], behind every screen, rather than by the screen itself. */
    internal val hosted: Boolean,
) {
    constructor() : this(hosted = false)

    var url by mutableStateOf<String?>(null)

    /** Screens showing this hosted backdrop right now: none, and the host draws nothing. */
    internal var users by mutableIntStateOf(0)
}

/** The backdrop of the screens under an [NpBackdropHost], else one of the screen's own. */
@Composable
fun rememberNpBackdropState(): NpBackdropState = LocalNpBackdrop.current ?: remember { NpBackdropState() }

private val LocalNpBackdrop = staticCompositionLocalOf<NpBackdropState?> { null }

/**
 * One backdrop for the screens of the rail, drawn behind [content]. A tab change keeps the poster
 * shown until the new screen's focus picks its own, which then fades in over it: changing tab no
 * longer goes through a dark screen while the new poster loads. A screen without a backdrop
 * (Direct, Guide) shows none.
 */
@Composable
fun NpBackdropHost(
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shared = remember { NpBackdropState(hosted = true) }
    if (visible && shared.users > 0) NpFocusBackdropLayers(shared)
    CompositionLocalProvider(LocalNpBackdrop provides shared, content)
}

/** Makes the backdrop show [url] while this element has the focus. */
fun Modifier.npBackdropSource(
    state: NpBackdropState,
    url: String?,
): Modifier = onFocusChanged { if (it.hasFocus) state.url = url }

/**
 * The colours of the focused title's poster behind a screen, as soft darkened gradients, so the black
 * does not look empty. No real blur (Android 12+ only, and costly on small boxes): the poster is
 * decoded at [BLUR_WIDTH] × [BLUR_HEIGHT] pixels, averaged into a few colour blocks ([BackdropMesh])
 * and stretched, which blends them for almost no memory. The veil is
 * drawn into that tiny bitmap ([BackdropVeil]), so the screen pays for one opaque image, not two
 * full-screen layers. It only changes once the focus rests [SETTLE_MS] on a title, so a fast scroll
 * loads nothing.
 */
@Composable
fun NpFocusBackdrop(
    state: NpBackdropState,
    modifier: Modifier = Modifier,
) {
    if (state.hosted) {
        // Drawn by the host, which outlives this screen.
        DisposableEffect(state) {
            state.users++
            onDispose { state.users-- }
        }
    } else {
        NpFocusBackdropLayers(state, modifier)
    }
}

@Composable
private fun NpFocusBackdropLayers(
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
    Box(modifier.fillMaxSize()) {
        BackdropLayers(shown?.takeIf { it.isNotBlank() }, NpTheme.colors.background.toArgb(), NpTheme.motion.reduced)
    }
}

/**
 * The new poster fades in over the one shown, which stays drawn below until the fade ends. The fade
 * changes the alpha of the image as it is drawn ([CompositingStrategy.ModulateAlpha]): no offscreen
 * layer, which on the reference box halves the cost of each frame of a focus move against a crossfade
 * of two layers. The fade starts once the new poster is decoded, so it never fades in an empty frame.
 * No poster: nothing is drawn, the app background shows through.
 */
@Composable
private fun BackdropLayers(
    url: String?,
    background: Int,
    reduced: Boolean,
) {
    var below by remember { mutableStateOf(url) }
    var above by remember { mutableStateOf<String?>(null) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(url) {
        if (url == below || url == null) {
            if (url == null) below = null
            above = null
            return@LaunchedEffect
        }
        fade.snapTo(0f)
        above = url
    }
    // One loop with stable keys: the poster that ends its fade moves below without being reloaded.
    listOfNotNull(below, above).forEach { layer ->
        key(layer) {
            val fading = layer == above
            BlurredPoster(
                url = layer,
                background = background,
                modifier = if (fading) Modifier.fadingWith(fade) else Modifier,
                onShown =
                    if (fading) {
                        {
                            if (reduced) fade.snapTo(1f) else fade.animateTo(1f, tween(FADE_MS))
                            below = layer
                            above = null
                        }
                    } else {
                        null
                    },
            )
        }
    }
}

/** Read in the draw phase: the fade redraws the poster, never recomposes it. */
private fun Modifier.fadingWith(fade: Animatable<Float, *>): Modifier =
    graphicsLayer {
        alpha = fade.value
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

@Composable
private fun BlurredPoster(
    url: String,
    background: Int,
    modifier: Modifier,
    onShown: (suspend () -> Unit)?,
) {
    val context = LocalContext.current
    val request =
        remember(url, background) {
            ImageRequest
                .Builder(context)
                .data(url)
                .size(BLUR_WIDTH, BLUR_HEIGHT)
                .transformations(
                    BackdropMesh(MESH_SATURATION, MESH_MAX_BRIGHTNESS),
                    BackdropVeil(background, VEIL_START, VEIL_END),
                ).crossfade(false)
                .build()
        }
    val painter =
        rememberAsyncImagePainter(request, contentScale = ContentScale.Crop, filterQuality = FilterQuality.Low)
    if (onShown != null) {
        LaunchedEffect(painter) {
            painter.state.first { it is AsyncImagePainter.State.Success || it is AsyncImagePainter.State.Error }
            onShown()
        }
    }
    Image(painter, contentDescription = null, modifier = modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

private const val SETTLE_MS = 300L
private const val FADE_MS = 300
private const val BLUR_WIDTH = 24
private const val BLUR_HEIGHT = 36
private const val MESH_SATURATION = 1.5f
private const val MESH_MAX_BRIGHTNESS = 0.55f
private const val VEIL_START = 0.82f
private const val VEIL_END = 0.55f

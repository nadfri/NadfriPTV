package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transformLatest

/** How the posters of the previous category are shown while those of the new one load. */
internal enum class PosterVeil { None, Veiled, Waiting }

/** A category already read changes without a flicker: the veil comes only after this. */
internal const val VEIL_DELAY_MS = 150L

/** Past this, three dots say it is still loading. */
internal const val DOTS_DELAY_MS = 600L

internal const val POSTER_VEIL_TAG = "np-poster-veil"
internal const val POSTER_DOTS_TAG = "np-poster-dots"

/** Same darkening as behind the open rail. */
private const val VEIL_ALPHA = 0.6f
private const val VEIL_FADE_MS = 120

/**
 * [PosterVeil.Veiled] once the old posters have stayed [VEIL_DELAY_MS] under the new heading,
 * [PosterVeil.Waiting] after [DOTS_DELAY_MS], [PosterVeil.None] as soon as they are gone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Boolean>.toPosterVeil(): Flow<PosterVeil> =
    transformLatest { stale ->
        emit(PosterVeil.None)
        if (stale) {
            delay(VEIL_DELAY_MS)
            emit(PosterVeil.Veiled)
            delay(DOTS_DELAY_MS - VEIL_DELAY_MS)
            emit(PosterVeil.Waiting)
        }
    }

@Composable
internal fun rememberPosterVeil(stale: Boolean): PosterVeil {
    val current = rememberUpdatedState(stale)
    val veil by remember { snapshotFlow { current.value }.toPosterVeil() }.collectAsState(PosterVeil.None)
    // Gone on the frame the new posters arrive, without waiting for the flow.
    return if (stale) veil else PosterVeil.None
}

/** Darkens the old posters (one rectangle, no layer) and, while it lasts, shows three still dots. */
@Composable
internal fun PosterVeilOverlay(veil: PosterVeil, modifier: Modifier = Modifier) {
    if (veil == PosterVeil.None) return
    val reduced = NpTheme.motion.reduced
    val alpha = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(VEIL_FADE_MS)) }
    val scrim = NpTheme.colors.background
    Box(
        modifier
            .testTag(POSTER_VEIL_TAG)
            .drawBehind { drawRect(scrim.copy(alpha = VEIL_ALPHA * alpha.value)) },
        contentAlignment = Alignment.Center,
    ) {
        if (veil == PosterVeil.Waiting) {
            Row(Modifier.testTag(POSTER_DOTS_TAG), horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
                repeat(DOTS) { Box(Modifier.size(DotSize).background(NpTheme.colors.textSecondary, CircleShape)) }
            }
        }
    }
}

private const val DOTS = 3
private val DotSize = 10.dp

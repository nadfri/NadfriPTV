package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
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

/** Past this, three dots say it is still loading. */
internal const val DOTS_DELAY_MS = 600L

internal const val POSTER_VEIL_TAG = "np-poster-veil"
internal const val POSTER_DOTS_TAG = "np-poster-dots"

/** Same darkening as behind the open rail. */
private const val VEIL_ALPHA = 0.6f

/**
 * [PosterVeil.Veiled] as soon as the old posters stay under the new heading, [PosterVeil.Waiting] after
 * [DOTS_DELAY_MS], [PosterVeil.None] as soon as they are gone. At once, not after a wait: on a TV box the
 * new titles come quickly, then building their cards freezes the screen about 0.6 s, so a veil that
 * waited never showed before the freeze.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Boolean>.toPosterVeil(): Flow<PosterVeil> =
    transformLatest { stale ->
        if (stale) {
            emit(PosterVeil.Veiled)
            delay(DOTS_DELAY_MS)
            emit(PosterVeil.Waiting)
        } else {
            emit(PosterVeil.None)
        }
    }

@Composable
internal fun rememberPosterVeil(stale: Boolean): PosterVeil {
    val current = rememberUpdatedState(stale)
    val veil by remember { snapshotFlow { current.value }.toPosterVeil() }.collectAsState(PosterVeil.None)
    return veilOf(stale, veil)
}

/**
 * On the very frame the posters go stale, and gone on the frame the new ones arrive, without waiting
 * for [flowed] (the flow answers a frame later).
 */
internal fun veilOf(stale: Boolean, flowed: PosterVeil): PosterVeil =
    when {
        !stale -> PosterVeil.None
        flowed == PosterVeil.Waiting -> PosterVeil.Waiting
        else -> PosterVeil.Veiled
    }

/**
 * Darkens the old posters (one rectangle, no layer) and, while it lasts, shows three still dots. No fade:
 * the freeze that follows would hold it at its first, invisible step.
 */
@Composable
internal fun PosterVeilOverlay(veil: PosterVeil, modifier: Modifier = Modifier) {
    if (veil == PosterVeil.None) return
    val scrim = NpTheme.colors.background
    Box(
        modifier
            .testTag(POSTER_VEIL_TAG)
            .drawBehind { drawRect(scrim.copy(alpha = VEIL_ALPHA)) },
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

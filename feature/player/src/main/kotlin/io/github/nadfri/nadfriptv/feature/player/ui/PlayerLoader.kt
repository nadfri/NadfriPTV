package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.feature.player.R
import kotlinx.coroutines.delay

/** The wait for a stream: the app's name and a turning halo, full screen or small over a stalled picture. */
@Composable
internal fun PlayerLoader(compact: Boolean) {
    var visible by remember(compact) { mutableStateOf(!compact) }
    if (compact) {
        LaunchedEffect(Unit) {
            delay(REBUFFER_DELAY_MS)
            visible = true
        }
    }
    if (!visible) return

    val accent = NpTheme.colors.accent
    // Plain black over the last picture of the channel left: a full-screen gradient is redrawn with each
    // frame of the halo, on the GPU a TV box is short of while it starts the stream.
    val backdrop = if (compact) Modifier else Modifier.background(Color.Black)
    Box(Modifier.fillMaxSize().then(backdrop), contentAlignment = Alignment.Center) {
        Brand(compact, accent)
    }
}

@Composable
private fun Brand(compact: Boolean, accent: Color) {
    val status = stringResource(if (compact) R.string.player_rebuffering else R.string.player_loading)
    val shape = RoundedCornerShape(10.dp)
    val surface =
        if (compact) {
            Modifier
                .background(Color.Black.copy(alpha = 0.9f), shape)
                .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
                .padding(horizontal = 13.dp, vertical = 10.dp)
        } else {
            Modifier
        }
    Row(
        modifier =
            surface.semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                stateDescription = status
            },
        horizontalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val name = stringResource(R.string.player_brand_name)
        Text(
            text =
                buildAnnotatedString {
                    append(name)
                    addStyle(SpanStyle(color = accent), name.length - "PTV".length, name.length)
                },
            color = Color.White,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        PlayHalo(if (compact) 21.dp else 32.dp, accent)
    }
}

@Composable
private fun PlayHalo(diameter: Dp, accent: Color) {
    val angle =
        if (NpTheme.motion.reduced) {
            null
        } else {
            rememberInfiniteTransition(label = "play halo").animateFloat(
                initialValue = -90f,
                targetValue = 270f,
                animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing)),
                label = "play halo angle",
            )
        }
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        // Its own layer: each turn redraws these few pixels only, not the screen around.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            drawCircle(Color.White.copy(alpha = 0.2f), radius = size.minDimension / 2 - inset, style = stroke)
            drawArc(
                color = accent,
                startAngle = angle?.value ?: -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke.width, size.height - stroke.width),
                style = stroke,
            )
        }
        Icon(NpIcons.Play, contentDescription = null, tint = accent, modifier = Modifier.size(diameter * 0.54f))
    }
}

private const val REBUFFER_DELAY_MS = 300L

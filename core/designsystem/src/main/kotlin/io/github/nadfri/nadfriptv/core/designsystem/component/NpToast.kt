package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

enum class NpToastStyle { Info, Error }

/**
 * A short message in a corner, over any screen: never focusable, so it takes nothing from the remote
 * and goes away on its own. The caller decides when [visible] turns false.
 */
@Composable
fun NpToast(
    visible: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    style: NpToastStyle = NpToastStyle.Info,
) {
    val reduced = NpTheme.motion.reduced
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduced) EnterTransition.None else fadeIn() + slideInVertically { it / 2 },
        exit = if (reduced) ExitTransition.None else fadeOut(),
    ) {
        val colors = NpTheme.colors
        Row(
            Modifier
                .widthIn(max = MaxWidth)
                .height(IntrinsicSize.Min)
                .clip(NpDimens.MediumShape)
                .background(colors.surface1)
                .border(1.dp, colors.surface2, NpDimens.MediumShape)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Box(
                Modifier
                    .width(StripeWidth)
                    .fillMaxHeight()
                    .background(if (style == NpToastStyle.Error) colors.live else colors.accent),
            )
            Column(
                Modifier.padding(horizontal = NpDimens.SpaceL, vertical = NpDimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                body?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary) }
            }
        }
    }
}

private val MaxWidth = 360.dp
private val StripeWidth = 4.dp

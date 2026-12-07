package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.npPosterWidth

/**
 * The last card of a row that goes on elsewhere (« Voir tout »), poster-sized: the [posters] of the next
 * titles piled up in a fan, then [label] and a [caption] such as « 128 films ». Without posters, an arrow
 * stands in for the pile. The ring alone marks the focus, as on a poster; the label turns to the accent.
 * As high as the screen's posters ([LocalNpPosterHeight]).
 */
@Composable
fun NpMoreCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    posters: List<String?> = emptyList(),
    caption: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val height = LocalNpPosterHeight.current
    Column(
        modifier =
            modifier
                .size(npPosterWidth(height), height)
                .zIndex(if (focused) 1f else 0f)
                .npClickable(interaction, Role.Button, onClick)
                .npFocusRing(focused, NpDimens.CardRadius, colors.accent)
                .background(colors.surface1, NpDimens.CardShape)
                .padding(bottom = NpDimens.SpaceM),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (posters.isEmpty()) Arrow() else Pile(posters.take(Fan.size))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (focused) colors.accent else colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Where each poster of the pile lies: the first in the middle, on top, the next two fanned out under it. */
private class Slot(val x: Dp, val y: Dp, val degrees: Float, val z: Float)

private val Fan =
    listOf(
        Slot(x = 0.dp, y = (-4).dp, degrees = 0f, z = 2f),
        Slot(x = (-22).dp, y = 4.dp, degrees = -9f, z = 1f),
        Slot(x = 22.dp, y = 4.dp, degrees = 8f, z = 0f),
    )

@Composable
private fun Pile(posters: List<String?>) {
    val colors = NpTheme.colors
    Box(Modifier.wrapContentSize(), contentAlignment = Alignment.Center) {
        posters.forEachIndexed { index, url ->
            val slot = Fan[index]
            Box(
                Modifier
                    .zIndex(slot.z)
                    .offset(slot.x, slot.y)
                    .rotate(slot.degrees)
                    // A thin edge of the card's colour sets each poster apart from the one under it.
                    .background(colors.surface1, NpDimens.SmallShape)
                    .padding(MiniEdge)
                    .size(MiniWidth, MiniHeight)
                    .clip(NpDimens.SmallShape)
                    .background(colors.surface2),
            ) {
                NpRemoteImage(url, MiniWidth, MiniHeight)
            }
        }
    }
}

@Composable
private fun Arrow() {
    val colors = NpTheme.colors
    Box(Modifier.size(40.dp).background(colors.surface2, NpDimens.PillShape), contentAlignment = Alignment.Center) {
        Icon(NpIcons.ArrowRight, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
    }
}

// Half a poster: the pile fits above the label and the image decodes at a small size.
private val MiniWidth = 54.dp
private val MiniHeight = 81.dp
private val MiniEdge = 1.5.dp

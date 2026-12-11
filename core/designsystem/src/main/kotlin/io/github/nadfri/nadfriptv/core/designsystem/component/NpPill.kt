package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.contentColorOn

enum class NpPillStyle { New, Live, Neutral }

/** [Compact] sits on a poster, where « É12 disponible » must hold in the width of a card. */
enum class NpPillSize { Regular, Compact }

/** Small non-focusable label: « 3 nouveaux épisodes », « EN DIRECT », « 4K »… */
@Composable
fun NpPill(
    text: String,
    modifier: Modifier = Modifier,
    style: NpPillStyle = NpPillStyle.New,
    size: NpPillSize = NpPillSize.Regular,
) {
    val colors = NpTheme.colors
    val container =
        when (style) {
            NpPillStyle.New -> colors.accent
            NpPillStyle.Live -> colors.live
            NpPillStyle.Neutral -> colors.surface2
        }
    val content = if (style == NpPillStyle.Neutral) colors.textPrimary else contentColorOn(container)
    Text(
        text = text,
        style =
            when (size) {
                NpPillSize.Regular -> MaterialTheme.typography.labelMedium
                NpPillSize.Compact -> MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.sp)
            },
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .background(container, NpDimens.PillShape)
                .padding(
                    horizontal = if (size == NpPillSize.Compact) NpDimens.SpaceXs + 2.dp else NpDimens.SpaceS + 2.dp,
                    vertical = if (size == NpPillSize.Compact) 2.dp else 3.dp,
                ),
    )
}

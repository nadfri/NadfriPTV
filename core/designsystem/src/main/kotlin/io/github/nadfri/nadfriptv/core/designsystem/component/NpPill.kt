package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.contentColorOn

enum class NpPillStyle { New, Live, Neutral }

/** Small non-focusable label: « 3 nouveaux épisodes », « EN DIRECT », « 4K »… */
@Composable
fun NpPill(
    text: String,
    modifier: Modifier = Modifier,
    style: NpPillStyle = NpPillStyle.New,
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
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .background(container, NpDimens.PillShape)
                .padding(horizontal = NpDimens.SpaceS + 2.dp, vertical = 3.dp),
    )
}

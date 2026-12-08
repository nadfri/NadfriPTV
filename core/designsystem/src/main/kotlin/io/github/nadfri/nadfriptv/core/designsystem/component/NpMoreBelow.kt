package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * A small ▼ in the bottom margin while [list] goes on below the screen: where rows are only ever
 * seen whole, the one that does not fit is not shown, so nothing else says that there is more.
 * Still, no animation, for old TVs.
 */
@Composable
fun NpMoreBelow(
    list: ScrollableState,
    modifier: Modifier = Modifier,
) {
    // Read here only: the screen around does not recompose when it changes.
    if (!list.canScrollForward) return
    Box(modifier.height(NpDimens.SafeVertical).testTag(NP_MORE_BELOW_TAG), contentAlignment = Alignment.Center) {
        Icon(
            NpIcons.ChevronDown,
            contentDescription = null,
            tint = NpTheme.colors.textTertiary,
            modifier = Modifier.size(ArrowSize),
        )
    }
}

const val NP_MORE_BELOW_TAG = "np-more-below"

private val ArrowSize = 20.dp

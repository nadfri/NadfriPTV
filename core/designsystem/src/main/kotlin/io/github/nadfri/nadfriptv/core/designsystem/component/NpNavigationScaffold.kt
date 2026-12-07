package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** How dark the content gets behind the open rail (share of the background colour drawn over it). */
private const val RAIL_SCRIM_ALPHA = 0.6f

/**
 * Screen frame with the navigation rail: icons beside the content, opening over it with the labels
 * while it has the focus. The content is laid out once, next to the icons: opening the rail never
 * re-measures the screen, it only dims it (drawn in the draw phase).
 *
 * One frame for every screen: with [selectedId] null (e.g. the player) the rail is hidden and the
 * content takes the whole screen, without being rebuilt. → and Back close the rail and give the
 * focus back where it was in the content. The screens of the rail share one backdrop ([NpBackdropHost]).
 * Set [showBackdrop] to false when the screen draws its own backdrop. Content far from the left
 * edge reaches the rail with ◀ through [npRailFocus].
 */
@Composable
fun NpNavigationScaffold(
    items: List<NpNavItem>,
    selectedId: String?,
    onSelect: (NpNavItem) -> Unit,
    appName: String,
    modifier: Modifier = Modifier,
    showBackdrop: Boolean = true,
    content: @Composable () -> Unit,
) {
    val contentFocus = remember { FocusRequester() }
    val railFocus = remember { FocusRequester() }
    val keys = remember { RailKeys(contentFocus) }
    var railOpen by remember { mutableStateOf(false) }
    val dimmed = railOpen && selectedId != null
    val scrim = NpTheme.colors.background
    val dim by animateFloatAsState(if (dimmed) RAIL_SCRIM_ALPHA else 0f, railAnimation(), label = "npRailScrim")
    Box(modifier.fillMaxSize().onPreviewKeyEvent { keys.handle(it.key, it.type, dimmed) }) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = if (selectedId != null) NpDimens.NavRailCollapsed else 0.dp)
                .drawWithContent {
                    drawContent()
                    if (dim > 0f) drawRect(scrim.copy(alpha = dim))
                }.focusRequester(contentFocus)
                .focusRestorer()
                .focusGroup(),
        ) {
            CompositionLocalProvider(LocalNpRailFocus provides railFocus.takeIf { selectedId != null }) {
                NpBackdropHost(visible = selectedId != null && showBackdrop, content)
            }
        }
        if (selectedId != null) {
            NpNavRail(
                items = items,
                selectedId = selectedId,
                onSelect = onSelect,
                appName = appName,
                modifier = Modifier.zIndex(1f),
                onOpenChange = { railOpen = it },
                selectedRequester = railFocus,
            )
        }
    }
}

private val LocalNpRailFocus = compositionLocalOf<FocusRequester?> { null }

/**
 * The rail's current destination, or null where the rail is hidden. For the leftmost control of a
 * row that does not start at the left edge: ◀ would otherwise land on whatever lies below-left.
 */
val npRailFocus: FocusRequester?
    @Composable @ReadOnlyComposable
    get() = LocalNpRailFocus.current

/** → and Back in the open rail go back to the content. Back acts on its press; its release is eaten. */
private class RailKeys(private val content: FocusRequester) {
    private var backReleasePending = false

    fun handle(key: Key, type: KeyEventType, railOpen: Boolean): Boolean =
        when {
            key == Key.Back && type == KeyEventType.KeyUp && backReleasePending -> {
                backReleasePending = false
                true
            }
            railOpen && type == KeyEventType.KeyDown && key in Leaving -> leave(key)
            else -> false
        }

    private fun leave(key: Key): Boolean {
        val left = content.requestFocus()
        if (left && key == Key.Back) backReleasePending = true
        return left
    }

    private companion object {
        val Leaving = setOf(Key.DirectionRight, Key.Back)
    }
}

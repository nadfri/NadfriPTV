package io.github.nadfri.nadfriptv.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * A sheet, or the player, opens over the screen it came from. That screen stays built underneath,
 * neither drawn nor focusable, and Back finds it as it was: rebuilding Films and its grid took 0.8 s
 * on a TV box.
 *
 * The player opens over too, not as a full scene: a sheet shown again after a full scene never got its
 * lifecycle back from Navigation 3. It then no longer read what the player had saved, and its Back
 * handler stayed off (Back skipped Films, or closed the app from Home).
 */
internal object SheetOver {
    private const val KEY = "nadfri.sheetOver"
    private const val PAGE = "nadfri.sheetOver.page"

    /** Metadata of an entry that opens over the previous one. */
    val metadata: Map<String, Any> = mapOf(KEY to true)

    /**
     * Metadata of a page that opens over the previous screen and stays built under the sheets it opens in
     * turn (the search: Back from a result's sheet finds the results as they were, then the section).
     */
    val page: Map<String, Any> = mapOf(KEY to true, PAGE to true)

    fun <T : Any> strategy(): SceneStrategy<T> = Strategy()

    /** Keeps the covered entries laid out as they were, skips drawing them, gives their focus back after. */
    fun <T : Any> decorator(top: () -> Any?): NavEntryDecorator<T> =
        NavEntryDecorator { entry -> Covered(covered = entry.contentKey != top()) { entry.Content() } }

    private class Strategy<T : Any> : SceneStrategy<T> {
        override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
            // The sheets on top, down to the screen or the page they came from: that one stays built.
            val sheets = entries.takeLastWhile { it.metadata[KEY] == true && it.metadata[PAGE] != true }
            val covered = entries.dropLast(sheets.size.coerceAtLeast(1))
            val over = entries.size >= 2 && entries.last().metadata[KEY] == true && covered.isNotEmpty()
            return if (over) Over(entries.last(), covered, entries.dropLast(1), onBack) else null
        }
    }

    /**
     * The top sheet over the screen (or page) the first sheet came from. A sheet between them (opened from
     * a sheet) is rebuilt on Back, as before, with its own first focus. Back is handled here, as a dialog
     * does: Navigation 3 would otherwise pop down to the scene under the sheet, taking the screen with it.
     */
    private class Over<T : Any>(
        private val top: NavEntry<T>,
        override val overlaidEntries: List<NavEntry<T>>,
        override val previousEntries: List<NavEntry<T>>,
        private val onBack: () -> Unit,
    ) : OverlayScene<T> {
        override val key: Any = top.contentKey
        override val entries: List<NavEntry<T>> = listOf(top)
        override val content: @Composable () -> Unit = {
            BackHandler(onBack = onBack)
            top.Content()
        }

        override fun equals(other: Any?) =
            other is Over<*> && other.top == top && other.overlaidEntries == overlaidEntries

        override fun hashCode() = 31 * top.hashCode() + overlaidEntries.hashCode()
    }
}

@Composable
private fun Covered(
    covered: Boolean,
    content: @Composable () -> Unit,
) {
    val focus = remember { CoveredFocus() }
    Box(Modifier.hiddenWhen(covered).focusRequester(focus.requester).focusGroup()) { content() }
    // Before the layout of the frame that hides the screen: its focused poster is still placed then.
    SideEffect { focus.onCovered(covered) }
    LaunchedEffect(covered) {
        if (!covered && focus.saved) {
            // Placed again on the next frame: then the focus goes back where the user left it.
            withFrameNanos {}
            focus.restore()
        }
    }
}

/** Where the focus was in a screen when a sheet covered it. */
private class CoveredFocus {
    val requester = FocusRequester()
    var saved = false
        private set
    private var covered = false

    fun onCovered(now: Boolean) {
        if (now && !covered) saved = requester.saveFocusedChild()
        covered = now
    }

    fun restore() {
        if (!requester.restoreFocusedChild()) requester.requestFocus()
        saved = false
    }
}

/**
 * While [hidden], the content is neither measured nor placed: it keeps its last layout and costs nothing
 * to draw. Placed again with the same constraints, nothing is measured anew.
 */
private fun Modifier.hiddenWhen(hidden: Boolean): Modifier =
    layout { measurable, constraints ->
        if (hidden) {
            layout(constraints.minWidth, constraints.minHeight) {}
        } else {
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
    }

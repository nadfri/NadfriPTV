package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey

/**
 * A tab picked in the rail opens at its top, focus on its first content, as a screen opened anew does.
 * Home stays under every tab (Back from a tab returns there), so its saved scroll outlived the rail:
 * it came back where it was left. Back still finds a screen as it was; only the rail starts it over.
 */
internal class TabReset private constructor(
    initial: Map<String, Int>,
) {
    /** How many times the rail opened each screen, by its route's text: a new count builds it afresh. */
    private val openings = mutableStateMapOf<String, Int>().apply { putAll(initial) }

    /** Opens [tab] from the rail: its stack replaces the old one and its screen starts at its top. */
    fun open(
        backStack: MutableList<NavKey>,
        tab: MainTab,
    ) {
        backStack.replaceWith(tab.backStack)
        val name = tab.route.toString()
        openings[name] = (openings[name] ?: 0) + 1
    }

    /**
     * Builds each entry under its opening count, so that a new count forgets what the old one saved.
     * The copy of the entry is only there to be handed its route, which an entry does not expose.
     */
    fun <T : Any> decorator(): NavEntryDecorator<T> =
        NavEntryDecorator { entry ->
            val counted = NavEntry(navEntry = entry) { route: T -> key(openings[route.toString()]) { entry.Content() } }
            counted.Content()
        }

    companion object {
        private val saver =
            Saver<TabReset, Map<String, Int>>(
                save = { HashMap(it.openings) },
                restore = { TabReset(it) },
            )

        @Composable
        fun remember(): TabReset = rememberSaveable(saver = saver) { TabReset(emptyMap()) }
    }
}

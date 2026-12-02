package io.github.nadfri.nadfriptv.core.ui.player

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An installed player the user can pick. The built-in one is not listed: it is always offered first. */
@Immutable
data class PlayerChoice(val packageName: String, val label: String)

/** The « Lecteur » button of a sheet: the remembered player, and the players while the list is open. */
@Immutable
data class PlayerPickerState(
    /** Null for the built-in player (ExoPlayer). */
    val name: String? = null,
    val packageName: String? = null,
    /** The installed players while the list is open, null when it is closed. */
    val choices: List<PlayerChoice>? = null,
)

/**
 * Picks the player the sheets play with, without playing anything: the choice is only remembered
 * and the button shows it. Shared by the movie and series sheets' ViewModels.
 */
class PlayerPicker(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    preferences: Flow<UserPreferences>,
    /** The installed players, read from the system: a call off the main thread. */
    private val installed: () -> List<PlayerChoice>,
    /** Remembers the player; null package is the built-in one. */
    private val save: suspend (packageName: String?, label: String?) -> Unit,
) {
    private val choices = MutableStateFlow<List<PlayerChoice>?>(null)

    val state: Flow<PlayerPickerState> =
        combine(preferences, choices) { prefs, open ->
            PlayerPickerState(prefs.defaultPlayerLabel, prefs.defaultPlayerPackage, open)
        }

    fun open() {
        scope.launch { choices.value = withContext(io) { installed() } }
    }

    /** [choice] null is the built-in player. */
    fun choose(choice: PlayerChoice?) {
        choices.value = null
        scope.launch { save(choice?.packageName, choice?.label) }
    }

    fun close() {
        choices.value = null
    }
}

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.R
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Text field for the remote (SPEC-UX screen 01): ▲ ▼ move between fields without opening the
 * keyboard, ◀ ▶ leave the field once the cursor reaches its edge, OK opens the keyboard, and the
 * keyboard's « Suivant » goes to the next field. [value] stays the source of truth: setting it
 * from outside (a pasted link filling several fields) updates the field.
 *
 * @param label shown above the field; empty for none (the search field says it in its placeholder).
 * @param keyboardOnFocus opens the keyboard as soon as the field takes the focus (the search page, where
 *   typing is all there is to do), instead of waiting for OK.
 * @param onDone the keyboard's « OK » or « Rechercher » ([ImeAction.Done], [ImeAction.Search]).
 */
@Composable
fun NpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Uri,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
    keyboardOnFocus: Boolean = false,
) {
    val state = rememberSyncedState(value, onValueChange)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // Off until OK is pressed: ▲ ▼ then move between fields without the keyboard popping up.
    var keyboardWanted by remember { mutableStateOf(keyboardOnFocus) }
    LaunchedEffect(focused) { if (!focused) keyboardWanted = keyboardOnFocus }
    var revealed by remember { mutableStateOf(false) }
    val colors = NpTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (focused) colors.accent else colors.textSecondary,
            )
        }
        PasswordRow(isPassword, revealed, onToggle = { revealed = !revealed }) {
            InnerField(
                state = state,
                interaction = interaction,
                obfuscation = obfuscationOf(isPassword, revealed),
                onOpenKeyboard = { keyboardWanted = true },
                keyboardOptions = keyboardOptionsOf(isPassword, keyboardType, imeAction, keyboardWanted),
                onKeyboardAction = { performDefault ->
                    if (imeAction == ImeAction.Done || imeAction == ImeAction.Search) onDone() else performDefault()
                },
                decorator = fieldDecorator(state, placeholder, focused, hasError = error != null),
            )
        }
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = colors.live)
        }
    }
}

private fun keyboardOptionsOf(
    isPassword: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    showOnFocus: Boolean,
) = KeyboardOptions(
    keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
    imeAction = imeAction,
    autoCorrectEnabled = false,
    showKeyboardOnFocus = showOnFocus,
)

/**
 * The field's own state, kept in step with [value]. Texts this field reported itself come back
 * from the parent later, sometimes after the user typed more: such an echo must never replace the
 * text. Only a value from elsewhere does. The initial value counts as reported, so a key typed
 * before the first frame is never wiped by it. Each echo is forgotten once back, so the parent can
 * set an earlier text again (Back emptying the search field).
 */
@Composable
private fun rememberSyncedState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val reported = remember { ArrayDeque<String>().apply { add(value) } }
    LaunchedEffect(value) {
        val echo = reported.indexOf(value)
        if (echo >= 0) {
            // An echo: it and the older ones skipped by the parent will not come back.
            repeat(echo + 1) { reported.removeFirst() }
        } else if (value != state.text.toString()) {
            reported.clear()
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            reported.addLast(text)
            if (reported.size > MAX_PENDING_ECHOES) reported.removeFirst()
            latestOnChange(text)
        }
    }
    return state
}

@Composable
private fun InnerField(
    state: TextFieldState,
    interaction: MutableInteractionSource,
    obfuscation: TextObfuscationMode?,
    onOpenKeyboard: () -> Unit,
    keyboardOptions: KeyboardOptions,
    onKeyboardAction: KeyboardActionHandler,
    decorator: TextFieldDecorator,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val modifier =
        Modifier.fillMaxWidth().remoteKeys(state, focusManager) {
            onOpenKeyboard()
            keyboard?.show()
        }
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = NpTheme.colors.textPrimary)
    val cursor = SolidColor(NpTheme.colors.accent)
    if (obfuscation != null) {
        BasicSecureTextField(
            state = state,
            modifier = modifier,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            interactionSource = interaction,
            cursorBrush = cursor,
            decorator = decorator,
            textObfuscationMode = obfuscation,
        )
    } else {
        BasicTextField(
            state = state,
            modifier = modifier,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interaction,
            cursorBrush = cursor,
            decorator = decorator,
        )
    }
}

/** Null for a plain field; how a password field hides its text otherwise. */
private fun obfuscationOf(
    isPassword: Boolean,
    revealed: Boolean,
): TextObfuscationMode? =
    when {
        !isPassword -> null
        revealed -> TextObfuscationMode.Visible
        else -> TextObfuscationMode.RevealLastTyped
    }

/** A password field gets an eye button on its right (▶ at the end of the text reaches it). */
@Composable
private fun PasswordRow(
    isPassword: Boolean,
    revealed: Boolean,
    onToggle: () -> Unit,
    field: @Composable () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { field() }
        if (isPassword) {
            NpIconButton(
                icon = if (revealed) NpIcons.EyeOff else NpIcons.Eye,
                contentDescription =
                    stringResource(
                        if (revealed) R.string.np_password_hide else R.string.np_password_show,
                    ),
                onClick = onToggle,
            )
        }
    }
}

/** ▲ ▼ ◀ ▶ and OK on a text field (see [remoteKey]). */
private fun Modifier.remoteKeys(
    state: TextFieldState,
    focusManager: FocusManager,
    openKeyboard: () -> Unit,
): Modifier =
    onPreviewKeyEvent { event ->
        event.type == KeyEventType.KeyDown && remoteKey(event.key, state, focusManager, openKeyboard)
    }

@Composable
private fun fieldDecorator(
    state: TextFieldState,
    placeholder: String,
    focused: Boolean,
    hasError: Boolean,
): TextFieldDecorator {
    val colors = NpTheme.colors
    val ringColor =
        when {
            focused -> colors.accent
            hasError -> colors.live
            else -> colors.surface2
        }
    val placeholderStyle = MaterialTheme.typography.bodyLarge
    return TextFieldDecorator { inner ->
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(FieldHeight)
                    .background(if (focused) colors.surface2 else colors.surface1, NpDimens.LargeShape)
                    .border(if (focused) 1.5.dp else 1.dp, ringColor, NpDimens.LargeShape)
                    .padding(horizontal = NpDimens.SpaceL),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, style = placeholderStyle, color = colors.textTertiary)
            }
            inner()
        }
    }
}

/** Remote keys on a text field; returns true when the key was used. */
private fun remoteKey(
    key: Key,
    state: TextFieldState,
    focusManager: FocusManager,
    openKeyboard: () -> Unit,
): Boolean {
    val selection = state.selection
    return when (key) {
        Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
        Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
        Key.DirectionLeft -> selection.collapsed && selection.start == 0 && focusManager.moveFocus(FocusDirection.Left)
        Key.DirectionRight ->
            selection.collapsed && selection.end == state.text.length && focusManager.moveFocus(FocusDirection.Right)
        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
            // Starting the input session is what shows the keyboard: a bare show() without one
            // is ignored on some TVs (seen on Android 14).
            openKeyboard()
            true
        }
        else -> false
    }
}

private val FieldHeight = 44.dp

/** Echoes still in flight while typing; a handful is plenty, even with a fast keyboard. */
private const val MAX_PENDING_ECHOES = 32

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey

/** Presses a key of the TV remote on whatever element has the focus. */
@OptIn(ExperimentalTestApi::class)
internal fun SemanticsNodeInteractionsProvider.pressRemote(key: Key) {
    onRoot().performKeyInput { pressKey(key) }
}

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpSelectionControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun okOnARadioRowSelectsIt() {
        compose.setContent {
            NpTheme {
                var language by remember { mutableStateOf("Français") }
                Column {
                    listOf("Français", "English").forEach { option ->
                        NpRadioRow(label = option, selected = option == language, onSelect = { language = option })
                    }
                }
            }
        }
        compose.onNodeWithText("Français").requestFocus()

        compose.pressRemote(Key.DirectionDown)
        compose.pressRemote(Key.DirectionCenter)

        compose.onNodeWithText("English").assertIsSelected()
        compose.onNodeWithText("Français").assertIsNotSelected()
    }

    @Test
    fun okOnASwitchTogglesIt() {
        compose.setContent {
            NpTheme {
                var on by remember { mutableStateOf(false) }
                NpSwitch(label = "Animations réduites", checked = on, onCheckedChange = { on = it })
            }
        }
        val switch = compose.onNodeWithText("Animations réduites")
        switch.assertIsOff()
        switch.requestFocus()

        compose.pressRemote(Key.DirectionCenter)

        switch.assertIsOn()
    }
}

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpBrowseControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun categoryRowsMoveWithTheArrowsAndSelectWithOk() {
        compose.setContent {
            NpTheme {
                var selected by remember { mutableStateOf("Sport") }
                Column(Modifier.width(200.dp)) {
                    listOf("Sport", "Info").forEach { name ->
                        NpCategoryRow(name, selected = name == selected, onClick = { selected = name }, count = "12")
                    }
                }
            }
        }
        compose.onNodeWithText("Sport").requestFocus()

        compose.pressRemote(Key.DirectionDown)
        compose.pressRemote(Key.DirectionCenter)

        compose.onNodeWithText("Info").assertIsFocused().assertIsSelected()
    }

    @Test
    fun guideCellsAreReachedWithLeftAndRight() {
        var opened = ""
        compose.setContent {
            NpTheme {
                Row {
                    NpGuideCell("Journal", "20:00 – 20:30", NpAiring.Past, onClick = {
                        opened = "Journal"
                    }, modifier = Modifier.width(120.dp))
                    NpGuideCell(
                        "Film",
                        "20:30 – 22:00",
                        NpAiring.Live,
                        onClick = { opened = "Film" },
                        modifier = Modifier.width(300.dp),
                    )
                }
            }
        }
        compose.onNodeWithText("Journal").requestFocus()

        compose.pressRemote(Key.DirectionRight)
        compose.pressRemote(Key.DirectionCenter)

        assertThat(opened).isEqualTo("Film")
    }
}

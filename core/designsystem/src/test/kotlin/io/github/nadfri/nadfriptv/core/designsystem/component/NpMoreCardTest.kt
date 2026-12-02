package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpMoreCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theRightArrowFromTheLastPosterReachesTheCardAndOkOpensIt() {
        var opened = 0
        compose.setContent {
            NpTheme {
                Row {
                    NpCard(title = "Dune", onClick = {})
                    NpMoreCard(label = "Voir tout", onClick = { opened++ })
                }
            }
        }
        compose.onNodeWithText("Dune").requestFocus()

        compose.pressRemote(Key.DirectionRight)
        compose.pressRemote(Key.DirectionCenter)

        compose.onNodeWithText("Voir tout").assertIsFocused()
        assertThat(opened).isEqualTo(1)
    }
}

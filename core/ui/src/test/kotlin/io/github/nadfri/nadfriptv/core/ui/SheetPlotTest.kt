package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class SheetPlotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aShortPlotHasNoSeeMore() {
        compose.setContent { NpTheme { SheetPlot("Un garçon et sa baguette.", maxLines = 2, title = "Mashle") } }

        compose.onNodeWithText("Voir plus").assertDoesNotExist()
    }

    @Test
    fun aCutPlotOpensInFullWithSeeMoreThenCloses() {
        val plot = List(40) { "Mash vit dans la forêt avec son père, loin de la magie." }.joinToString(" ")
        compose.setContent { NpTheme { SheetPlot(plot, maxLines = 2, title = "Mashle") } }

        compose.onNodeWithText("Voir plus").requestFocus()
        compose.onNodeWithText("Voir plus").performKeyInput { pressKey(Key.DirectionCenter) }

        compose.onNodeWithText("Mashle").assertExists()
        assertThat(compose.onAllNodesWithText(plot).fetchSemanticsNodes()).hasSize(2)
        compose.onNodeWithText("Fermer").assertIsFocused()
        compose.onNodeWithText("Fermer").performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithText("Mashle").assertDoesNotExist()
    }
}

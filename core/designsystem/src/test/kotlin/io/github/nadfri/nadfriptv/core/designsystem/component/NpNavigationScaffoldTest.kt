package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpNavigationScaffoldTest {
    @get:Rule
    val compose = createComposeRule()

    private val items = listOf(NpNavItem("home", "Accueil", NpIcons.Home), NpNavItem("movies", "Films", NpIcons.Movies))

    /** Brightness (0–1) of the content just right of the open rail, where text used to look cut off. */
    private fun brightnessRightOfOpenRail(): Float {
        val image = compose.onRoot().captureToImage().toPixelMap()
        val x = with(compose.density) { (NpDimens.NavRailExpanded + 16.dp).roundToPx() }
        return image[x, image.height / 2].red
    }

    private fun setScaffold() {
        compose.setContent {
            NpTheme(NpThemeSettings(reducedMotion = true)) {
                NpNavigationScaffold(items, selectedId = "home", onSelect = {}, appName = "NadfriPTV") {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        NpButton(text = "Contenu", onClick = {})
                    }
                }
            }
        }
    }

    @Test
    fun contentStaysBrightWhileItHasTheFocus() {
        setScaffold()
        compose.onNodeWithText("Contenu").requestFocus()

        assertThat(brightnessRightOfOpenRail()).isGreaterThan(0.9f)
    }

    @Test
    fun contentBehindTheOpenRailIsDimmedSoCutTextDoesNotStandOut() {
        setScaffold()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.waitForIdle()

        assertThat(brightnessRightOfOpenRail()).isLessThan(0.5f)
    }
}

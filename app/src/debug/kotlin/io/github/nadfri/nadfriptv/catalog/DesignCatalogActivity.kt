package io.github.nadfri.nadfriptv.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeId
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings

/** Debug-only gallery of every Np component, to check focus and themes with the remote. */
class DesignCatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var themeName by rememberSaveable { mutableStateOf(NpThemeId.MidnightAmber.name) }
            var highContrast by rememberSaveable { mutableStateOf(false) }
            var reducedMotion by rememberSaveable { mutableStateOf(false) }
            val settings = NpThemeSettings(NpThemeId.valueOf(themeName), null, highContrast, reducedMotion)
            NpTheme(settings) {
                DesignCatalogScreen(
                    settings = settings,
                    onThemeChange = { themeName = it.name },
                    onHighContrastChange = { highContrast = it },
                    onReducedMotionChange = { reducedMotion = it },
                )
            }
        }
    }
}

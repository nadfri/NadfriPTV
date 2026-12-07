package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpCategoryRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aLongNameIsCutOnOneLineThenShownInFullOnceFocused() {
        val name = "VIP ✪ FIFA World Cup 2026"
        compose.setContent {
            NpTheme { NpCategoryRow(name, selected = true, onClick = {}, modifier = Modifier.width(120.dp)) }
        }
        assertThat(textLayout(name).lineCount).isEqualTo(1)
        assertThat(textLayout(name).hasVisualOverflow).isTrue()

        compose.onNodeWithText(name).requestFocus()

        val focused = textLayout(name)
        assertThat(focused.lineCount).isEqualTo(1)
        assertThat(focused.hasVisualOverflow).isFalse()
    }

    private fun textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(results)
        return results.single()
    }
}

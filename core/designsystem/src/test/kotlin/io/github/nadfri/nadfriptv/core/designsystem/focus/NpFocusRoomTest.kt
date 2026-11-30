package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpFocusRoomTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a list gets room around its items while they stay in place`() {
        compose.setContent {
            Column {
                Box(Modifier.height(40.dp).testTag("above"))
                LazyColumn(
                    Modifier.size(200.dp).npFocusRoom(12.dp).testTag("list"),
                    contentPadding = npFocusRoomPadding(room = 12.dp),
                ) {
                    item { Box(Modifier.size(50.dp).testTag("first")) }
                }
                Box(Modifier.fillMaxSize().testTag("below"))
            }
        }
        val list = compose.onNodeWithTag("list").getBoundsInRoot()
        val first = compose.onNodeWithTag("first").getBoundsInRoot()
        // The list draws 12 dp past its slot on every side...
        assertThat(list.top.value).isWithin(0.5f).of(28f)
        assertThat(list.left.value).isWithin(0.5f).of(-12f)
        // ...but its first item and the next element are where they would be without it.
        assertThat(first.top.value).isWithin(0.5f).of(40f)
        assertThat(first.left.value).isWithin(0.5f).of(0f)
        assertThat(
            compose
                .onNodeWithTag("below")
                .getBoundsInRoot()
                .top.value,
        ).isWithin(0.5f).of(240f)
    }
}

package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpFormControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun okOnATabSelectsIt() {
        compose.setContent {
            NpTheme {
                var selected by remember { mutableIntStateOf(0) }
                NpTabs(listOf("Xtream Codes", "Lien M3U", "Fichier local"), selected, onSelect = { selected = it })
            }
        }
        compose.onNodeWithText("Xtream Codes").requestFocus()

        compose.pressRemote(Key.DirectionRight)
        compose.pressRemote(Key.DirectionCenter)

        compose.onNodeWithText("Lien M3U").assertIsSelected()
        compose.onNodeWithText("Xtream Codes").assertIsNotSelected()
    }

    @Test
    fun aTextFieldTakesInputAndShowsItsError() {
        var typed = ""
        compose.setContent {
            NpTheme {
                var value by remember { mutableStateOf("") }
                NpTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        typed = it
                    },
                    label = "Nom d'utilisateur",
                    placeholder = "identifiant",
                    error = "Champ obligatoire",
                )
            }
        }
        compose.onNodeWithText("Champ obligatoire").assertExists()

        compose.onNode(hasSetTextAction()).performTextInput("demo")

        compose.runOnIdle { assertThat(typed).isEqualTo("demo") }
    }

    @Test
    fun arrowsMoveBetweenFieldsWithoutTyping() {
        compose.setContent {
            NpTheme {
                androidx.compose.foundation.layout.Column {
                    NpTextField(value = "", onValueChange = {}, label = "Serveur")
                    NpTextField(value = "", onValueChange = {}, label = "Utilisateur")
                }
            }
        }
        compose.onAllNodes(hasSetTextAction())[0].requestFocus()

        compose.pressRemote(Key.DirectionDown)

        compose.onAllNodes(hasSetTextAction())[1].assertIsFocused()
        compose.pressRemote(Key.DirectionUp)
        compose.onAllNodes(hasSetTextAction())[0].assertIsFocused()
    }

    @Test
    fun aValueSetFromOutsideShowsInTheField() {
        var value by mutableStateOf("")
        compose.setContent {
            NpTheme {
                NpTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = "Utilisateur",
                )
            }
        }

        value = "jean"

        compose.onNode(hasSetTextAction()).assertTextEquals("jean")
    }

    @Test
    fun emptyingTheValueFromOutsideEmptiesTheField() {
        // Bug seen on the emulator: Back on the search page emptied the query, the field kept « stitch »,
        // its first value « » being taken for an echo of what it had reported.
        var value by mutableStateOf("")
        compose.setContent {
            NpTheme {
                NpTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = "Recherche",
                )
            }
        }
        val field = compose.onNode(hasSetTextAction())

        field.performTextInput("stitch")
        compose.waitForIdle()
        value = ""

        field.assertTextEquals("")
    }

    @Test
    fun aLateEchoOfAnOlderValueNeverErasesWhatWasTyped() {
        // Bug seen on the emulator: typing fast, the parent's echo of "1" arrived after "10" was typed,
        // and the field went back to "1". Here the parent applies the echo late on purpose.
        var value by mutableStateOf("")
        val reported = mutableListOf<String>()
        compose.setContent {
            NpTheme {
                NpTextField(
                    value = value,
                    onValueChange = { reported += it },
                    label = "Serveur",
                )
            }
        }
        val field = compose.onNode(hasSetTextAction())

        field.performTextInput("1")
        field.performTextInput("0")
        value = "1"

        field.assertTextEquals("10")
    }

    @Test
    fun aPasswordFieldIsMarkedAsPassword() {
        compose.setContent {
            NpTheme { NpTextField(value = "secret", onValueChange = {}, label = "Mot de passe", isPassword = true) }
        }

        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }

    @Test
    fun aProgressBarWithoutTotalIsIndeterminate() {
        compose.setContent {
            NpTheme {
                NpProgressBar(fraction = null)
            }
        }

        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo.Indeterminate,
                ),
            )
    }
}

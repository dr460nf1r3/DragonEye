package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_IN_PIXELS
import org.dr460nf1r3.dragoneye.testing.screens.WithKeyboard
import org.dr460nf1r3.dragoneye.testing.screens.assertAboveKeyboard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The list of this sheet scrolls, and its main button does not. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_IN_PIXELS, fontScale = 2f)
class OptionsKeyboardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the whole main button stays above the keyboard below many options`() {
        val hosts = customVariable("instance", List(60) { "web-$it.example.org:9100" }, isMulti = true)
        compose.setContent {
            WithKeyboard {
                ValueChoice(
                    variable = hosts,
                    onChoose = {},
                    onRetry = {},
                    onSignIn = {},
                    onClose = {},
                    onSearch = { Outcome.Success(emptyList()) },
                )
            }
        }

        compose.onNodeWithText("Apply").assertAboveKeyboard()
    }
}

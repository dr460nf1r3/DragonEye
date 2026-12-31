package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.feature.alerts.silenceChoice
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_IN_PIXELS
import org.dr460nf1r3.dragoneye.testing.screens.WithKeyboard
import org.dr460nf1r3.dragoneye.testing.screens.assertAboveKeyboard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_IN_PIXELS, fontScale = 2f)
class SilenceSheetKeyboardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the whole main button is above the keyboard after a scroll`() {
        val choice = silenceChoice()
        compose.setContent {
            WithKeyboard {
                SilenceForm(
                    choice = choice,
                    zone = ZoneOffset.UTC,
                    onSilence = { _, _ -> },
                    onEdit = { _, _ -> },
                    onClose = {},
                )
            }
        }

        compose.onNodeWithText("Silence until", substring = true).performScrollTo().assertAboveKeyboard()
    }
}

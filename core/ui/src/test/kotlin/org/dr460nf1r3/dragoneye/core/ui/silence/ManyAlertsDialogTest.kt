package org.dr460nf1r3.dragoneye.core.ui.silence

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ManyAlertsDialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `each refused unlock has its own reason`() {
        var refusal by mutableStateOf<UnlockResult.Refused?>(null)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                ManyAlertsDialog(alerts = 12, refusal = refusal, onConfirm = {}, onCancel = {})
            }
        }
        compose.onNodeWithText("Nothing is saved yet", substring = true).assertDoesNotExist()

        val reasons =
            mapOf(
                UnlockResult.Dismissed to "you must unlock to confirm",
                UnlockResult.NoScreenLock to "this phone has no screen lock",
                UnlockResult.NoPrompt to "cannot show the unlock",
                UnlockResult.Failed("Too many attempts") to "Too many attempts",
            )
        reasons.forEach { (reason, text) ->
            compose.runOnIdle { refusal = reason }
            compose.onNodeWithText(text, substring = true).assertIsDisplayed()
        }
    }
}

package org.dr460nf1r3.dragoneye.lock

import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

private const val SECRET = "CPU of the server"

@RunWith(RobolectricTestRunner::class)
class AppLockGateTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(LockState.LOCKED)
    private var prompts = 0
    private var answer: (UnlockResult) -> Unit = {}

    @Before
    fun showGate() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                AppLockGate(
                    state = state,
                    onUnlock = { state = LockState.OPEN },
                    prompt = { onResult ->
                        answer = onResult
                        UnlockPrompt { prompts++ }
                    },
                ) { Text(SECRET) }
            }
        }
    }

    @Test
    fun `asks once and shows the content only after the check`() {
        compose.onNodeWithText(SECRET).assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, prompts) }

        compose.runOnIdle { answer(UnlockResult.Unlocked) }

        compose.onNodeWithText(SECRET).assertIsDisplayed()
    }

    @Test
    fun `shows neither content nor prompt until the setting is loaded`() {
        compose.runOnIdle { state = LockState.UNKNOWN }

        compose.onNodeWithText(SECRET).assertDoesNotExist()
        compose.onNodeWithText("Unlock").assertDoesNotExist()
    }

    @Test
    fun `a dismissed prompt stays closed until the user taps the button`() {
        compose.runOnIdle { answer(UnlockResult.Dismissed) }
        compose.onNodeWithText(SECRET).assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, prompts) }

        compose.onNodeWithText("Unlock").performClick()

        compose.runOnIdle { assertEquals(2, prompts) }
    }

    @Test
    fun `a failed check shows the reason of Android`() {
        compose.runOnIdle { answer(UnlockResult.Failed("Too many attempts")) }

        compose.onNodeWithText("Too many attempts").assertIsDisplayed()
        compose.onNodeWithText(SECRET).assertDoesNotExist()
    }

    @Test
    fun `without a screen lock the user can open the settings of Android`() {
        compose.runOnIdle { answer(UnlockResult.NoScreenLock) }

        compose.onNodeWithText("Open security settings").performClick()

        val opened = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Settings.ACTION_SECURITY_SETTINGS, opened.action)
        compose.onNodeWithText(SECRET).assertDoesNotExist()
    }
}

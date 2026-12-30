package org.dr460nf1r3.dragoneye.link

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import org.dr460nf1r3.dragoneye.backup.NO_REPAIR
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PROFILE = "Home"

@RunWith(RobolectricTestRunner::class)
class AppSetupGateTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val settings = FakeAppLockSettings()

    @Test
    fun `without an app lock the setup is open`() {
        show()

        compose.onNodeWithText(PROFILE).assertIsDisplayed()
    }

    @Test
    fun `the app lock covers the setup`() {
        settings.enabled.value = true
        show()

        compose.onNodeWithText(PROFILE).assertDoesNotExist()
        compose.onNodeWithText("Unlock").assertIsDisplayed()
    }

    @Test
    fun `an open setup is locked again when the user leaves it`() {
        show()
        settings.enabled.value = true
        compose.onNodeWithText(PROFILE).assertIsDisplayed()

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        compose.onNodeWithText(PROFILE).assertDoesNotExist()
    }

    private fun show() =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { AppSetupGate(settings, NO_REPAIR).Guard { Text(PROFILE) } }
        }
}

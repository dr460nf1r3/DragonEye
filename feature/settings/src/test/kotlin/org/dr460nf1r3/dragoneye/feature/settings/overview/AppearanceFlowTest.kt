package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppearanceFlowTest {
    @get:Rule(order = 0)
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    @get:Rule(order = 1)
    val compose = createComposeRule()

    /** The screen shows the state from before the first tap, because a stored choice needs time to come back to it. */
    @Test
    fun `a second fast choice keeps the first one`() {
        val settings = FakeAppearanceSettings()
        val viewModel =
            SettingsViewModel(
                profiles = FakeProfileStore(),
                sessions = FakeSessions(),
                appLock = FakeAppLockSettings(),
                screenLock = { true },
                unlock = FakeDeviceUnlock(),
                appearance = settings,
            )
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                AppearanceChoices(Appearance(), AppearanceActions(viewModel::setThemeMode, viewModel::setThemeColors))
            }
        }

        compose.onNodeWithText("DragonEye colours").performClick()
        compose.onNodeWithText("Dark").performClick()

        compose.runOnIdle { assertEquals(Appearance(ThemeColors.BRAND, ThemeMode.DARK), settings.appearance.value) }
    }
}

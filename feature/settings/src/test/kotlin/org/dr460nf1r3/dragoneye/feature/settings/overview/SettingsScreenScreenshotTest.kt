package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.feature.settings.update.NO_ACTIONS
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdatesState
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.highContrastPicture
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// High enough for the last row above the button.
private const val TALL = "w400dp-h1320dp-notnight-xhdpi"
private const val TALL_DARK = "w400dp-h1320dp-night-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenScreenshotTest {
    private val filled =
        SettingsState.Content(
            profiles =
                listOf(
                    ProfileSummary(id = HOME.id, name = "Home", isActive = true, session = DRAGON),
                    ProfileSummary(id = WORK.id, name = "Work", isActive = false, session = SessionState.SignedOut),
                ),
            appLock = AppLockOption.ON,
        )

    @Test
    @Config(qualifiers = TALL)
    fun light() = capture("Settings_light", filled)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun dark() = capture("Settings_dark", filled)

    @Test
    @Config(qualifiers = GERMAN + TALL)
    fun german() = capture("Settings_german", filled)

    @Test
    @Config(qualifiers = PHONE)
    fun empty() = capture("Settings_empty", SettingsState.Content(emptyList(), AppLockOption.UNAVAILABLE))

    @Test
    @Config(qualifiers = TALL)
    fun refused() = capture("Settings_lock_refused", filled.copy(refusal = UnlockResult.Dismissed))

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = capture("Settings_wide", filled)

    @Test
    @Config(qualifiers = TALL)
    fun `high contrast`() = highContrastPicture("Settings_high_contrast") { Screen(filled) }

    private fun capture(
        name: String,
        state: SettingsState,
    ) = picture(name) { Screen(state) }
}

@Composable
private fun Screen(state: SettingsState) {
    SettingsScreen(
        state = state,
        updates = UpdatesState(installed = "1.2.0"),
        updateActions = NO_ACTIONS,
        onBack = {},
        onOpenProfile = {},
        onAddProfile = {},
        onOpenNotifications = {},
        onAppLockChange = {},
        appearanceActions = AppearanceActions(),
    )
}

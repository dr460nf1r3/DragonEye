package org.dr460nf1r3.dragoneye.feature.settings.overview

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.PHONE
import org.dr460nf1r3.dragoneye.feature.settings.PHONE_AT_NIGHT
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
import org.dr460nf1r3.dragoneye.feature.settings.update.NO_ACTIONS
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdatesState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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
    @Config(qualifiers = PHONE)
    fun light() = capture("Settings_light", filled)

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun dark() = capture("Settings_dark", filled)

    @Test
    @Config(qualifiers = PHONE)
    fun empty() = capture("Settings_empty", SettingsState.Content(emptyList(), AppLockOption.UNAVAILABLE))

    @Test
    @Config(qualifiers = PHONE)
    fun refused() = capture("Settings_lock_refused", filled.copy(refusal = UnlockResult.Dismissed))

    private fun capture(
        name: String,
        state: SettingsState,
    ) = captureScreen(name) {
        SettingsScreen(
            state = state,
            updates = UpdatesState(installed = "1.2.0"),
            updateActions = NO_ACTIONS,
            onBack = {},
            onOpenProfile = {},
            onAddProfile = {},
            onOpenNotifications = {},
            onAppLockChange = {},
        )
    }
}

package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** The actions of a notification on the locked phone. */
@Composable
internal fun LockScreenSection(
    isOn: Boolean,
    isAppLockEnabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Section(stringResource(R.string.notifications_lock_screen)) {
        ActionSwitch(
            name = stringResource(R.string.notifications_lock_screen_actions),
            hint = stringResource(R.string.notifications_lock_screen_actions_hint),
            isOn = isOn,
            isAppLockEnabled = isAppLockEnabled,
            onChange = onChange,
        )
    }
}

/** The actions in the app of the watch. */
@Composable
internal fun WatchSection(
    isOn: Boolean,
    isAppLockEnabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Section(stringResource(R.string.notifications_watch)) {
        ActionSwitch(
            name = stringResource(R.string.notifications_watch_actions),
            hint = stringResource(R.string.notifications_watch_actions_hint),
            isOn = isOn,
            isAppLockEnabled = isAppLockEnabled,
            onChange = onChange,
        )
    }
}

/** The app lock permits no action outside of the app, so it looks off then. The choice of the user stays. */
@Composable
private fun ActionSwitch(
    name: String,
    hint: String,
    isOn: Boolean,
    isAppLockEnabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SwitchRow(
        name = name,
        hint = if (isAppLockEnabled) stringResource(R.string.notifications_not_with_app_lock) else hint,
        isOn = isOn && !isAppLockEnabled,
        onChange = onChange,
        isEnabled = !isAppLockEnabled,
    )
}

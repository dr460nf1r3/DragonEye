package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** The part of the screen that is about all profiles. */
@Composable
internal fun RuleSections(
    rules: NotificationRules,
    isAppLockEnabled: Boolean,
    onChange: ((NotificationRules) -> NotificationRules) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) {
        SeveritySection(rules, onChange)
        QuietHoursSection(
            hours = rules.quietHours,
            onChange = { change -> onChange { it.copy(quietHours = change(it.quietHours)) } },
        )
        SilenceSection(
            rule = rules.silences,
            onChange = { change -> onChange { it.copy(silences = change(it.silences)) } },
        )
        Section(stringResource(R.string.notifications_lock_screen)) {
            SwitchRow(
                name = stringResource(R.string.notifications_lock_screen_actions),
                hint =
                    stringResource(
                        if (isAppLockEnabled) {
                            R.string.notifications_lock_screen_app_lock
                        } else {
                            R.string.notifications_lock_screen_actions_hint
                        },
                    ),
                isOn = rules.areLockScreenActionsEnabled && !isAppLockEnabled,
                onChange = { isOn -> onChange { it.copy(areLockScreenActionsEnabled = isOn) } },
                isEnabled = !isAppLockEnabled,
            )
        }
    }
}

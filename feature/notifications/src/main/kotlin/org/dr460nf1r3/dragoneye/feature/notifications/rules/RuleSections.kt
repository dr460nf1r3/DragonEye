package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The part of the screen that is about all profiles. */
@Composable
internal fun RuleSections(
    state: RuleState,
    onChange: ((NotificationRules) -> NotificationRules) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rules = state.rules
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
        LockScreenSection(
            isOn = rules.areLockScreenActionsEnabled,
            isAppLockEnabled = state.isAppLockEnabled,
            onChange = { isOn -> onChange { it.copy(areLockScreenActionsEnabled = isOn) } },
        )
        if (state.hasWatch) {
            WatchSection(
                isOn = rules.areWatchActionsEnabled,
                isAppLockEnabled = state.isAppLockEnabled,
                onChange = { isOn -> onChange { it.copy(areWatchActionsEnabled = isOn) } },
            )
        }
    }
}

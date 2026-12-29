package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules

/** The [rules] for all profiles, and what decides which of them the user can change. */
@Immutable
internal data class RuleState(
    val rules: NotificationRules = NotificationRules(),
    val isAppLockEnabled: Boolean = false,
    val hasWatch: Boolean = false,
)

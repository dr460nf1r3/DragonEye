package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import java.time.ZonedDateTime

/** How loud each alert is on this phone. The relay does not know them and sends all alerts. */
@Serializable
public data class NotificationRules(
    /** A severity that is not here has the default of [ruleOf]. */
    val severities: Map<AlertSeverity, SeverityRule> = emptyMap(),
    /** Null if the user has no quiet hours. */
    val quietHours: QuietHours? = null,
    /** Whether a person who cannot unlock the phone can acknowledge and silence alerts. */
    val areLockScreenActionsEnabled: Boolean = false,
)

public fun NotificationRules.ruleOf(severity: AlertSeverity): SeverityRule =
    severities[severity] ?: when (severity) {
        AlertSeverity.CRITICAL -> SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SOUND)
        AlertSeverity.WARNING, AlertSeverity.OTHER -> SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT)
        AlertSeverity.INFO -> SeverityRule(usual = Delivery.SILENT, quiet = Delivery.SILENT)
    }

public fun NotificationRules.deliveryOf(
    severity: AlertSeverity,
    moment: ZonedDateTime,
): Delivery = ruleOf(severity).run { if (quietHours != null && moment in quietHours) quiet else usual }

/**
 * Whether Android must ask for the unlock before the [action]. Check it again when the action runs, because the user
 * can change the rule while the notification is there.
 */
public fun NotificationRules.needsUnlock(
    action: NotificationAction,
    isAppLockEnabled: Boolean,
): Boolean = !action.isWrite || isAppLockEnabled || !areLockScreenActionsEnabled

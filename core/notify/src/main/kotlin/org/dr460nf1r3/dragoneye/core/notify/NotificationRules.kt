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
    /** Whether a person who cannot unlock the phone can silence alerts, and extend or end silences. */
    val areLockScreenActionsEnabled: Boolean = false,
    val silences: SilenceRule = SilenceRule(),
    /** Whether a watch can silence alerts. The watch must have a screen lock and be unlocked in each case. */
    val areWatchActionsEnabled: Boolean = true,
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

/** A silence has no severity, so it is never as loud in the quiet hours as an alert can be. */
internal fun NotificationRules.silenceDeliveryAt(moment: ZonedDateTime): Delivery =
    if (quietHours != null && moment in quietHours) Delivery.SILENT else Delivery.SOUND

/**
 * Whether Android must ask for the unlock before a [NotificationAction] or a [SilenceAction]. Check it again when the
 * action runs, because the user can change the rule while the notification is there.
 */
public fun NotificationRules.needsUnlock(isAppLockEnabled: Boolean): Boolean =
    isAppLockEnabled || !areLockScreenActionsEnabled

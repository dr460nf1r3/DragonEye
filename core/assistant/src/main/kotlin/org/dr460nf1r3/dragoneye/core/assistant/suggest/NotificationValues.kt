package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.notify.ruleOf

/**
 * What the assistant can suggest for the notifications. The first two values belong to the profile, and the others to
 * the phone.
 */
@Serializable
public data class NotificationValues(
    /** Empty is all receivers. */
    val receivers: Set<String>,
    val matchers: List<LabelMatcher>,
    /** Each severity has a rule here. */
    val severities: Map<AlertSeverity, SeverityRule>,
    val quietHours: QuietHours?,
)

internal suspend fun NotificationStore.valuesOf(profile: ProfileId): NotificationValues =
    notificationValuesOf(state(profile).first(), rules.first())

private fun notificationValuesOf(
    profile: ProfileNotifications,
    rules: NotificationRules,
): NotificationValues =
    NotificationValues(
        receivers = profile.receivers,
        matchers = profile.matchers,
        severities = AlertSeverity.entries.associateWith(rules::ruleOf),
        quietHours = rules.quietHours,
    )

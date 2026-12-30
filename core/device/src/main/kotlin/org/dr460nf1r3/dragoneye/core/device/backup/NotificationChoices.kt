package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.notify.POLLING_PERIODS
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushChoice

/** What the user chose about the notifications of a profile. The rest of the state belongs to one phone. */
@Serializable
internal data class NotificationChoices(
    val choice: PushChoice,
    val receivers: Set<String>,
    val matchers: List<LabelMatcher>,
    val pollingMinutes: Int,
) {
    val isValid: Boolean get() = pollingMinutes in POLLING_PERIODS && matchers.all { it.isValid }

    fun toState(): ProfileNotifications =
        ProfileNotifications(
            choice = choice,
            receivers = receivers,
            matchers = matchers,
            pollingMinutes = pollingMinutes,
        )
}

internal fun ProfileNotifications.choices(): NotificationChoices =
    NotificationChoices(
        choice = choice,
        receivers = receivers,
        matchers = matchers,
        pollingMinutes = pollingMinutes,
    )

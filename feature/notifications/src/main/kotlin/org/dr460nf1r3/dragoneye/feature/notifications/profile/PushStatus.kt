package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.pollingPeriod
import java.time.Instant

/** How the alerts of a profile reach the phone at the moment. */
internal sealed interface PushStatus {
    data object Off : PushStatus

    data object NoAlertmanager : PushStatus

    data class Polling(
        val minutes: Int,
    ) : PushStatus

    /** The push service or the relay did not answer yet. */
    data object Registering : PushStatus

    data class Registered(
        val way: PushWay,
        val at: Instant,
    ) : PushStatus

    data class Failed(
        val problem: PushProblem,
        /** Null if the relay never accepted this phone. */
        val lastRegistration: Instant?,
        /** The words of the relay. */
        val refusal: String? = null,
    ) : PushStatus
}

/** A registration that belongs to an earlier relay URL does not count. */
internal fun Profile.pushStatus(state: ProfileNotifications): PushStatus {
    val problem = state.problem
    val period = pollingPeriod(state)
    return when {
        state.choice == PushChoice.OFF -> PushStatus.Off
        alertmanagerUid == null -> PushStatus.NoAlertmanager
        period != null -> PushStatus.Polling(period.toMinutes().toInt())
        problem != null -> PushStatus.Failed(problem, registrationOf(state)?.at, state.refusal)
        else -> registrationOf(state) ?: PushStatus.Registering
    }
}

private fun Profile.registrationOf(state: ProfileNotifications): PushStatus.Registered? {
    val way = state.way
    val time = state.registeredAt
    return if (state.relayUrl == relayUrl && way != null && time != null) PushStatus.Registered(way, time) else null
}

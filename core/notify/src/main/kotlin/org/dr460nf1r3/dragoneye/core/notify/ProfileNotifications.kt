package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The choices of the user for one profile, and the state of its notifications. It has no endpoint. */
@Serializable
public data class ProfileNotifications(
    val choice: PushChoice = PushChoice.AUTOMATIC,
    /** The receivers of Alertmanager whose alerts the user wants. Empty is all of them. */
    val receivers: Set<String> = emptySet(),
    /** The user wants only the alerts that match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
    /** Only for a profile without a relay. */
    val pollingMinutes: Int = 15,
    /** Null if the profile has no registration with a relay. */
    val device: DeviceId? = null,
    /** The relay to which the [device] belongs. */
    val relayUrl: String? = null,
    val way: PushWay? = null,
    /** The last time that the relay accepted an endpoint. */
    @Serializable(InstantSerializer::class)
    val registeredAt: Instant? = null,
    val problem: PushProblem? = null,
    /** The words of the relay for the [problem]. */
    val refusal: String? = null,
    /** The last answer of the relay about the user of the token. Null if the relay is older than its users. */
    val account: RelayAccount? = null,
    val shown: ShownAlerts = emptyMap(),
    /** What a refresh could not show yet, because it failed or the user wants to see it later. */
    val waiting: RefreshScope = RefreshScope.Alerts(emptySet()),
    /** The silences for which the user saw a notification, with the end that it had. */
    val silences: Map<
        SilenceId,
        @Serializable(InstantSerializer::class)
        Instant,
    > = emptyMap(),
)

/** Alerts that still wait become all alerts, so the next user of the profile misses none. */
internal fun ProfileNotifications.withoutAlerts(): ProfileNotifications =
    copy(shown = emptyMap(), waiting = waiting.withoutNames(), silences = emptyMap())

/** The same user usually signs in again. An alert that this user saw and that still fires then comes back. */
internal fun ProfileNotifications.hidden(): ProfileNotifications =
    withoutAlerts().let { if (shown.isEmpty()) it else it.copy(waiting = RefreshScope.Everything()) }

internal fun ProfileNotifications.withoutDevice(): ProfileNotifications =
    copy(
        device = null,
        relayUrl = null,
        way = null,
        registeredAt = null,
        problem = null,
        refusal = null,
        account = null,
    )

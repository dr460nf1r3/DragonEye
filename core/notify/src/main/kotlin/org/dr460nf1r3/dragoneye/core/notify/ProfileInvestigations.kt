package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The investigations of one profile. An alert group without a notification has none. */
@Serializable
public data class ProfileInvestigations(
    val groups: Map<NotificationKey, Investigation> = emptyMap(),
    /** When the last ones started, for the limit of one hour. */
    val starts: List<
        @Serializable(InstantSerializer::class)
        Instant,
    > = emptyList(),
)

/**
 * What is left after a refresh at the time [now]. A group whose alerts are only silenced keeps its result, because the
 * user can take the silence back. Nobody needs the work for a group that is not [visible]. An attempt that runs for too
 * long waits again, because its process can have ended.
 */
internal fun ProfileInvestigations.refreshed(
    visible: Set<NotificationKey>,
    silenced: Set<NotificationKey>,
    now: Instant,
): ProfileInvestigations =
    copy(
        groups =
            groups
                .filter { (group, work) -> group in if (work.state.isResult) visible + silenced else visible }
                .mapValues { (_, work) ->
                    if (work.state.isOverdueAt(now)) work.copy(state = InvestigationState.Waiting) else work
                },
    )

private fun InvestigationState.isOverdueAt(now: Instant): Boolean =
    this is InvestigationState.Running && since + Investigation.TIME_LIMIT < now

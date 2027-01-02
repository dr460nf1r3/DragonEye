package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/**
 * The investigations in the store and in the notifications. A time [queuedAt][Investigation.queuedAt] names the work of
 * a group, so work that another one replaced can change nothing any more.
 */
public class ShownInvestigations(
    private val store: InvestigationStore,
    private val shown: ShownNotifications,
) {
    /** Null after the end of the group or of the session. */
    public fun investigation(
        profile: ProfileId,
        group: NotificationKey,
    ): Flow<Investigation?> = store.state(profile).map { it.groups[group] }.distinctUntilChanged()

    /**
     * Writes the [change] into the store and then into the notification. A failure of the store does not prevent the
     * second one. Changes nothing after the end of the group or for another owner of the profile.
     */
    public suspend fun change(
        profile: Profile,
        group: NotificationKey,
        queuedAt: Instant,
        change: (Investigation) -> Investigation,
    ) {
        shown.change(profile) {
            val current = investigation(profile.id, group).first()
            if (current?.queuedAt == queuedAt) {
                store.updateState(profile.id) { it.with(group, queuedAt, change) }
                shown.display.showInvestigation(profile, group, change(current).state.takeIf { it.isVisible })
            }
        }
    }

    /** For a group whose alerts are over. The next refresh removes its notification. */
    public suspend fun remove(
        profile: Profile,
        group: NotificationKey,
        queuedAt: Instant,
    ) {
        shown.change(profile) { store.updateState(profile.id) { it.with(group, queuedAt) { null } } }
    }

    private fun ProfileInvestigations.with(
        group: NotificationKey,
        queuedAt: Instant,
        change: (Investigation) -> Investigation?,
    ): ProfileInvestigations {
        val current = groups[group]?.takeIf { it.queuedAt == queuedAt } ?: return this
        val changed = change(current)
        return copy(groups = if (changed == null) groups - group else groups + (group to changed))
    }
}

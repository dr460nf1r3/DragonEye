package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * The notifications of each profile, together with the state that names their alerts. Both belong to one user of one
 * Grafana. A change runs alone, so an answer that was on its way cannot bring back what the app took away. The app
 * must have only one of it.
 */
public class ShownNotifications(
    internal val store: NotificationStore,
    internal val display: NotificationDisplay,
    private val profiles: ProfileStore,
    private val isSignedIn: suspend (ProfileId) -> Boolean,
) : ProfileData {
    private val turn = Mutex()

    /**
     * The choices of the user stay. The end of a session keeps the notification that the app cannot read an alert,
     * because it can be the one that says that the session is over.
     */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        turn.withLock {
            val change =
                if (end == ProfileEnd.SESSION_ENDED) {
                    display.removeAlerts(profile)
                    ProfileNotifications::hidden
                } else {
                    display.removeAll(profile)
                    ProfileNotifications::withoutAlerts
                }
            if (hasState(profile)) store.updateState(profile, change) else Outcome.Success(Unit)
        }

    /** Runs the [change] unless the answer is from a session that ended or from another Grafana. */
    public suspend fun change(
        profile: Profile,
        change: suspend () -> Unit,
    ) {
        turn.withLock { if (isCurrent(profile) && isSignedIn(profile.id)) change() }
    }

    /**
     * Keeps the [scope] of a refresh that showed nothing, for the next one. No other message names these alerts again
     * until Alertmanager repeats them. Without a session the state names none, so the next refresh shows all alerts.
     */
    internal suspend fun keep(
        profile: Profile,
        scope: RefreshScope,
    ): Outcome<Unit> =
        turn.withLock {
            if (!isCurrent(profile)) return Outcome.Success(Unit)
            val hasNames = isSignedIn(profile.id)
            store.updateState(profile.id) { state ->
                val all = state.waiting + scope
                val waiting = if (all is RefreshScope.Alerts) RefreshScope.naming(all.fingerprints) else all
                state.copy(waiting = if (hasNames) waiting else waiting.withoutNames())
            }
        }

    /** A profile without a login only has a device while its user did not sign out. */
    internal suspend fun report(
        profile: Profile,
        report: suspend () -> Unit,
    ) {
        turn.withLock {
            val isExpected = isSignedIn(profile.id) || store.state(profile.id).first().device != null
            if (isExpected && isCurrent(profile)) report()
        }
    }

    // The state of a removed profile goes with the store.
    private suspend fun hasState(profile: ProfileId) = profiles.profiles.first().any { it.id == profile }

    private suspend fun isCurrent(profile: Profile) =
        profiles.profiles.first().any { it.id == profile.id && it.grafanaUrl == profile.grafanaUrl }
}

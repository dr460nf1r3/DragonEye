package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * The notifications that the user sees, and the state that says which ones. The app must have only one of it, because
 * an alert that a refresh reads for a user who signs out meanwhile must not appear.
 */
public class NotificationBoard(
    internal val store: NotificationStore,
    internal val display: NotificationDisplay,
) : ProfileData {
    private val turn = Mutex()
    private val ends = mutableMapOf<ProfileId, Int>()

    /** Call it before the request whose answer the [Page] shows. */
    public suspend fun open(profile: ProfileId): Page = turn.withLock { Page(profile, endsOf(profile)) }

    private fun endsOf(profile: ProfileId): Int = ends[profile] ?: 0

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        val isSessionOnly = end == ProfileEnd.SESSION_ENDED
        val change = if (isSessionOnly) ProfileNotifications::hidden else ProfileNotifications::withoutAlerts
        turn.withLock {
            ends[profile] = endsOf(profile) + 1
            display.remove(profile, isErrorKept = isSessionOnly)
            val state = store.state(profile).first()
            if (change(state) != state) store.updateState(profile, change)
        }
    }

    public inner class Page internal constructor(
        private val profile: ProfileId,
        private val end: Int,
    ) {
        /** Does nothing after the end of the session that the page belongs to. */
        public suspend fun change(work: suspend () -> Unit) {
            turn.withLock { if (endsOf(profile) == end) work() }
        }
    }
}

private fun ProfileNotifications.withoutAlerts(): ProfileNotifications =
    copy(shown = emptyMap(), silences = emptyMap(), waiting = RefreshScope.Alerts(emptySet()))

// The alerts that still fire come back after the next login.
private fun ProfileNotifications.hidden(): ProfileNotifications {
    val seen = shown.values.flatMapTo(mutableSetOf()) { it.keys }
    return withoutAlerts().copy(waiting = waiting + RefreshScope.naming(seen))
}

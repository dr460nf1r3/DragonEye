package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * The active profile for one screen, which each view model has for itself. What the screen started with, for example
 * the query of a link, belongs to one user of one Grafana, so it must never go to another one.
 */
public interface OwnProfile {
    /**
     * Null without a profile, and for good when another profile, another Grafana URL or another user follows. The end
     * of the session is no other user, because a request then fails by itself and the same user can sign in again.
     */
    public val profile: Flow<Profile?>
}

/** The profile for one request or one write. */
public suspend fun OwnProfile.current(): Profile? = profile.first()

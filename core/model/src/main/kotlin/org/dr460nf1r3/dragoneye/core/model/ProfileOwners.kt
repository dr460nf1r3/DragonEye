package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Says whose data a profile has now. Another user or another Grafana is another owner, and a value of the owner before
 * is never shown to the next one.
 */
public interface ProfileOwners {
    /** Null without a session. Null also if the [profile] was deleted or has another address now. */
    public fun owner(profile: Profile): Flow<String?>
}

/** The owner at this moment. */
public suspend fun ProfileOwners.ownerOf(profile: Profile): String? = owner(profile).first()

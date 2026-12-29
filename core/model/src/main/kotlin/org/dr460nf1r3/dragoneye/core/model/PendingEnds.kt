package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/**
 * The ends whose deletion is not complete. They survive the process, so the next one deletes what this one could not.
 * Until then no store may show the data of such a profile, whoever its user is now.
 */
public interface PendingEnds {
    public val ends: Flow<Set<PendingEnd>>

    /**
     * After a sign-out and a deletion, the profile is also one of the [EndedLogins]. Does not fail. Without free
     * storage, the end counts until the process ends.
     */
    public suspend fun add(end: PendingEnd)

    public suspend fun remove(end: PendingEnd)
}

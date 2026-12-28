package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Keeps the queries on the device. Each profile has its own, because another stack has other metrics.
 *
 * A query can name hosts and services, so the log belongs to the user of the profile. Another user does not see it, and
 * without a session the log is empty.
 */
public interface QueryLogStore {
    public fun log(profile: ProfileId): Flow<QueryLog>

    /**
     * Changes the log in one step, so two changes at the same time do not lose one of them. The log stays as it is if
     * the device cannot write it, or without a session.
     */
    public suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit>

    /** For the end of a session. The saved queries stay, because they are the work of their user. */
    public suspend fun forgetHistory(profile: ProfileId)

    /** Removes all queries of all users. */
    public suspend fun delete(profile: ProfileId): Outcome<Unit>
}

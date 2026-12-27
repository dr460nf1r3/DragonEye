package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Keeps the queries on the device. Each profile has its own, because another stack has other metrics. */
public interface QueryLogStore {
    public fun log(profile: ProfileId): Flow<QueryLog>

    /**
     * Changes the log in one step, so two changes at the same time do not lose one of them. The log stays as it is if
     * the device cannot write it.
     */
    public suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit>
}

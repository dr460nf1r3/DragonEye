package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

class FakeQueryLogStore : QueryLogStore {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    private val logs = MutableStateFlow(emptyMap<ProfileId, QueryLog>())

    override fun log(profile: ProfileId): Flow<QueryLog> = logs.map { it[profile] ?: QueryLog() }

    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> = error.orElse { logs.update { it + (profile to change(it[profile] ?: QueryLog())) } }
}

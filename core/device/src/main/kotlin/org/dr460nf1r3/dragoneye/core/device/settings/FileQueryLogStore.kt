package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.io.IOException

internal class FileQueryLogStore(
    private val file: DataStore<StoredQueries>,
    private val logger: Logger,
) : QueryLogStore {
    override fun log(profile: ProfileId): Flow<QueryLog> =
        file.data.map { it.logs[profile] ?: QueryLog() }.distinctUntilChanged()

    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> =
        try {
            file.updateData { stored ->
                StoredQueries(stored.logs + (profile to change(stored.logs[profile] ?: QueryLog())))
            }
            Outcome.Success(Unit)
        } catch (exception: IOException) {
            logger.warn("The queries were not saved", exception)
            Outcome.Failure(StackError.StorageFailed)
        }

    /** A profile that is deleted takes its queries with it. They go first, so the user can repeat a failed delete. */
    fun deletedWith(profiles: ProfileStore): ProfileStore =
        object : ProfileStore by profiles {
            override suspend fun delete(id: ProfileId) {
                file.updateData { StoredQueries(it.logs - id) }
                profiles.delete(id)
            }
        }
}

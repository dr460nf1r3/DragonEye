package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

/** After the end of a session, only the same user reads the log again. */
internal class FileQueryLogStore(
    private val file: DataStore<StoredQueries>,
    private val owners: StoredProfileOwners,
    private val logger: Logger,
) : QueryLogStore,
    ProfileData {
    override fun log(profile: ProfileId): Flow<QueryLog> =
        combine(file.data, owners.owner(profile)) { stored, owner -> stored.logOf(profile, owner) }
            .distinctUntilChanged()

    /** The owner is read during the write, so a write cannot come after the deletion of a sign-out. */
    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> {
        var hasOwner = false
        val written =
            file.save(logger, "queries") { stored ->
                val owner = owners.owner(profile).first()
                hasOwner = owner != null
                if (owner == null) stored else stored.changed(profile, owner, change)
            }
        return written.then { if (hasOwner) written else Outcome.Failure(StackError.SignedOut) }
    }

    private fun StoredQueries.changed(
        profile: ProfileId,
        owner: String,
        change: (QueryLog) -> QueryLog,
    ) = StoredQueries(logs + (profile to OwnedQueryLog(owner, change(logOf(profile, owner)))))

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.SESSION_ENDED -> {
                Outcome.Success(Unit)
            }

            ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.MOVED -> {
                file.save(logger, "queries") { StoredQueries(it.logs - profile) }
            }
        }
}

package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

/** A log belongs to the owner that [owners] gives for its profile. */
internal class FileQueryLogStore(
    storage: SealedStorage,
    logger: Logger,
    owners: StoredProfileOwners,
) : QueryLogStore,
    ProfileData {
    private val file =
        OwnedFile(
            file = storage.open(CONTENT, JsonDataSerializer(serializer<StoredQueries>(), StoredQueries())),
            content = CONTENT,
            empty = StoredQueries(),
            logger = logger,
            owners = owners,
        )

    override fun log(profile: ProfileId): Flow<QueryLog> =
        file.valueOf(profile, nothing = QueryLog()) { stored, user -> stored.logOf(profile, user) }

    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> =
        file.update(profile) { stored, user -> stored.with(profile, user, change(stored.logOf(profile, user))) }

    /**
     * Gives the queries of an older version to the user of the session. Call it at the start of the process, because
     * nobody knows this user after a sign-out.
     */
    suspend fun adoptOldLogs() {
        file.save { it.adopted() }
    }

    /** All users of the [profile] by their digest, without what its pending [ends] still have to delete. */
    suspend fun users(
        profile: ProfileId,
        ends: List<ProfileEnd>,
    ): Outcome<Map<String, QueryLog>?> =
        file.read().then { stored ->
            Outcome.Success(ends.fold(stored.adopted()) { left, end -> left.after(profile, end) }.users[profile])
        }

    suspend fun addUsers(
        profile: ProfileId,
        users: Map<String, QueryLog>,
    ): Outcome<Unit> = file.save { it.copy(users = it.users + (profile to users)) }

    private suspend fun StoredQueries.adopted(): StoredQueries =
        logs.entries.fold(this) { all, (profile, log) ->
            file.ownerOf(profile)?.let { all.with(profile, it, log) } ?: all
        }

    /** The saved queries are the work of their user, who can sign in again. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = file.save { it.after(profile, end) }

    private fun StoredQueries.after(
        profile: ProfileId,
        end: ProfileEnd,
    ): StoredQueries =
        when (end) {
            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> withoutHistory(profile)
            ProfileEnd.DELETED, ProfileEnd.MOVED -> without(profile)
        }

    private companion object {
        const val CONTENT = "queries"
    }
}

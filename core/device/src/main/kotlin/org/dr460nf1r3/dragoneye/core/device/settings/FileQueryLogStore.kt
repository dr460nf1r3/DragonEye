package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** A log belongs to the owner that [owners] gives for its profile. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class FileQueryLogStore(
    storage: SealedStorage,
    private val logger: Logger,
    private val owners: StoredProfileOwners,
) : QueryLogStore,
    ProfileData {
    private val file = storage.open(CONTENT, JsonDataSerializer(serializer<StoredQueries>(), StoredQueries()))
    private val stored: Flow<StoredQueries> =
        file.data.retryWhen { cause, attempt ->
            if (cause is IOException) {
                if (attempt == 0L) logger.warn("The $CONTENT cannot be read", cause)
                emit(StoredQueries())
                delay(RETRY)
            }
            cause is IOException
        }

    override fun log(profile: ProfileId): Flow<QueryLog> =
        owners
            .owner(profile)
            .flatMapLatest { owner -> owner?.let { logOf(profile, it) } ?: flowOf(QueryLog()) }
            .distinctUntilChanged()

    /** Asks for the user in the change, so a query that ran before a sign-out is not written after it. */
    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> {
        var isSignedIn = true
        val written =
            file.save(logger, CONTENT) { stored ->
                val user = ownerOf(profile)
                isSignedIn = user != null
                if (user == null) stored else stored.with(profile, user, change(stored.logOf(profile, user)))
            }
        return if (isSignedIn) written else Outcome.Failure(StackError.SignedOut)
    }

    /**
     * Gives the queries of an older version to the user of the session. Call it at the start of the process, because
     * nobody knows this user after a sign-out.
     */
    suspend fun adoptOldLogs() {
        file.save(logger, CONTENT) { it.adopted() }
    }

    /** All users of the [profile] by their digest, without what its pending [ends] still have to delete. */
    suspend fun users(
        profile: ProfileId,
        ends: List<ProfileEnd>,
    ): Outcome<Map<String, QueryLog>?> =
        file.data.read(logger, CONTENT).then { stored ->
            Outcome.Success(ends.fold(stored.adopted()) { left, end -> left.after(profile, end) }.users[profile])
        }

    suspend fun addUsers(
        profile: ProfileId,
        users: Map<String, QueryLog>,
    ): Outcome<Unit> = file.save(logger, CONTENT) { it.copy(users = it.users + (profile to users)) }

    private suspend fun StoredQueries.adopted(): StoredQueries =
        logs.entries.fold(this) { all, (profile, log) ->
            ownerOf(profile)?.let { all.with(profile, it, log) } ?: all
        }

    /** The saved queries are the work of their user, who can sign in again. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = file.save(logger, CONTENT) { it.after(profile, end) }

    private fun StoredQueries.after(
        profile: ProfileId,
        end: ProfileEnd,
    ): StoredQueries =
        when (end) {
            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> withoutHistory(profile)
            ProfileEnd.DELETED, ProfileEnd.MOVED -> without(profile)
        }

    private fun logOf(
        profile: ProfileId,
        user: String,
    ): Flow<QueryLog> = stored.map { it.logOf(profile, user) }

    private suspend fun ownerOf(profile: ProfileId): String? = owners.owner(profile).first()

    private companion object {
        const val CONTENT = "queries"

        /** A busy Keystore answers again after some seconds. */
        val RETRY = 5.seconds
    }
}

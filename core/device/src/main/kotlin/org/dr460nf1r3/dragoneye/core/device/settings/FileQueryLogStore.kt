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
import org.dr460nf1r3.dragoneye.core.device.digestOf
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** The logs belong to the user that [userOf] gives for a profile, or null without a session. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class FileQueryLogStore(
    storage: SealedStorage,
    private val logger: Logger,
    private val userOf: (ProfileId) -> Flow<String?>,
) : QueryLogStore {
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
        userOf(profile)
            .flatMapLatest { user -> user?.let { logOf(profile, digestOf(it)) } ?: flowOf(QueryLog()) }
            .distinctUntilChanged()

    /** Asks for the user in the change, so a query that ran before a sign-out is not written after it. */
    override suspend fun update(
        profile: ProfileId,
        change: (QueryLog) -> QueryLog,
    ): Outcome<Unit> {
        var isSignedIn = true
        val written =
            file.save(logger, CONTENT) { stored ->
                val user = userDigest(profile)
                isSignedIn = user != null
                if (user == null) stored else stored.with(profile, user, change(stored.logOf(profile, user)))
            }
        return if (isSignedIn) written else Outcome.Failure(StackError.SignedOut)
    }

    override suspend fun forgetHistory(profile: ProfileId) {
        file.save(logger, CONTENT) { it.withoutHistory(profile, userDigest(profile)) }
    }

    override suspend fun delete(profile: ProfileId): Outcome<Unit> = file.save(logger, CONTENT) { it.without(profile) }

    private fun logOf(
        profile: ProfileId,
        user: String,
    ): Flow<QueryLog> = stored.map { it.logOf(profile, user) }

    private suspend fun userDigest(profile: ProfileId): String? = userOf(profile).first()?.let(::digestOf)

    private companion object {
        const val CONTENT = "queries"

        /** A busy Keystore answers again after some seconds. */
        val RETRY = 5.seconds
    }
}

package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private val PAUSE = 5.seconds

/**
 * The encrypted file with the logins. A device without free storage gives an error and does not crash the app.
 *
 * Nobody gets an [ended] login, because its sign-out is only not in the file yet. Each write also deletes these logins.
 * It gives those of a sign-out to [onDrop], because only this write knows what has to end at the server.
 */
internal class SessionVault(
    storage: SealedStorage,
    private val ended: EndedLogins,
    private val logger: Logger,
    private val onDrop: (StoredSession) -> Unit = {},
) {
    private val file = storage.open("sessions", JsonDataSerializer(serializer<StoredLogins>(), StoredLogins()))

    private val turn = Mutex()

    /** Null while the file cannot be read, for example because the Android Keystore is busy. */
    val logins: Flow<StoredLogins?> =
        combine<_, _, StoredLogins?>(file.data, ended.profiles) { saved, ended -> saved.without(ended) }
            .retryWhen { cause, attempt -> (cause is IOException).also { if (it) waitAfter(cause, attempt) } }
            .distinctUntilChanged()

    private suspend fun FlowCollector<StoredLogins?>.waitAfter(
        cause: Throwable,
        attempt: Long,
    ) {
        if (attempt == 0L) logger.warn("The logins cannot be read", cause)
        emit(null)
        delay(PAUSE)
    }

    suspend fun read(): Outcome<StoredLogins> =
        logins.first()?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.StorageFailed)

    /** Gives what is in the file after the change. */
    suspend fun update(change: (StoredLogins) -> StoredLogins): Outcome<StoredLogins> =
        write(deleted = null, change).then { Outcome.Success(it.after) }

    private suspend fun write(
        deleted: ProfileId?,
        change: (StoredLogins) -> StoredLogins,
    ): Outcome<Write> =
        turn.withLock {
            try {
                val left = ended.profiles.first()
                val signedOut = ended.signedOut.first()
                var before = StoredLogins()
                val after =
                    file.updateData { logins ->
                        before = logins
                        change(logins.without(left))
                    }
                if (left.isNotEmpty()) ended.onDeleted(left)
                left
                    .intersect(signedOut)
                    .minus(setOfNotNull(deleted))
                    .mapNotNull(before.sessions::get)
                    .forEach(onDrop)
                Outcome.Success(Write(before, after))
            } catch (exception: IOException) {
                logger.warn("The logins cannot be saved", exception)
                Outcome.Failure(StackError.StorageFailed)
            }
        }

    /**
     * Deletes the login, a login that waits for the browser, and the token of the relay. Gives the login that was in
     * the file, which [onDrop] does not get.
     */
    suspend fun delete(profile: ProfileId): Outcome<StoredSession?> =
        write(deleted = profile) { it.without(setOf(profile)) }.then { Outcome.Success(it.before.sessions[profile]) }

    /** Deletes each login that an earlier sign-out could not delete. */
    suspend fun deleteEnded(): Outcome<Unit> =
        if (ended.profiles.first().isEmpty()) Outcome.Success(Unit) else update { it }.then { Outcome.Success(Unit) }

    /** Replaces the token of the relay of the [profile], or deletes it without a [relay]. */
    suspend fun keepRelay(
        profile: ProfileId,
        relay: StoredRelay?,
    ): Outcome<Unit> =
        update { logins ->
            logins.copy(relays = logins.relays - profile + listOfNotNull(relay).map { profile to it })
        }.then { Outcome.Success(Unit) }

    /** Drops a login of the same profile that waits for the browser, or its redirect replaces the [session]. */
    suspend fun add(session: StoredSession): Outcome<StoredLogins> {
        val id = session.profile.id
        return update { logins ->
            logins.copy(
                sessions = logins.sessions + (id to session),
                pending = logins.pending?.takeIf { it.profile.id != id },
            )
        }
    }

    /** Puts [next] in the place of [session], or removes it if [next] is null. Another session stays as it is. */
    suspend fun replace(
        session: StoredSession,
        next: StoredSession?,
    ): Outcome<StoredLogins> {
        val id = session.profile.id
        return update { logins ->
            when {
                logins.sessions[id] != session -> logins
                next == null -> logins.copy(sessions = logins.sessions - id)
                else -> logins.copy(sessions = logins.sessions + (id to next))
            }
        }
    }

    private data class Write(
        val before: StoredLogins,
        val after: StoredLogins,
    )
}

private fun StoredLogins.without(profiles: Set<ProfileId>): StoredLogins =
    copy(
        sessions = sessions - profiles,
        pending = pending?.takeIf { it.profile.id !in profiles },
        relays = relays - profiles,
    )

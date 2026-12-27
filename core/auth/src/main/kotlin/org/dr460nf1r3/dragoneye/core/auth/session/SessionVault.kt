package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.IOException

/** The encrypted file with the logins. A device without free storage gives an error and does not crash the app. */
internal class SessionVault(
    storage: SealedStorage,
    private val logger: Logger,
) {
    private val file = storage.open("sessions", JsonDataSerializer(serializer<StoredLogins>(), StoredLogins()))

    val logins: Flow<StoredLogins> =
        file.data.catch { cause ->
            if (cause !is IOException) throw cause
            logger.warn("The logins cannot be read", cause)
            emit(StoredLogins())
        }

    suspend fun read(): StoredLogins = logins.first()

    /** Gives what is in the file after the change. */
    suspend fun update(change: (StoredLogins) -> StoredLogins): Outcome<StoredLogins> =
        try {
            Outcome.Success(file.updateData { change(it) })
        } catch (exception: IOException) {
            logger.warn("The logins cannot be saved", exception)
            Outcome.Failure(StackError.StorageFailed)
        }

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
}

package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/**
 * One [file] with the work of each user of each profile. Only the user that the [owners] give for a profile can read
 * or change it. The log names the file by its [content], and a file that cannot be read is [empty].
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class OwnedFile<T>(
    private val file: DataStore<T>,
    private val content: String,
    empty: T,
    private val logger: Logger,
    private val owners: StoredProfileOwners,
) {
    private val stored: Flow<T> =
        file.data.retryWhen { cause, attempt ->
            if (cause is IOException) {
                if (attempt == 0L) logger.warn("The $content cannot be read", cause)
                emit(empty)
                delay(RETRY)
            }
            cause is IOException
        }

    /** What the [select] finds for the user of the [profile], or [nothing] without a user. */
    fun <V> valueOf(
        profile: ProfileId,
        nothing: V,
        select: (T, user: String) -> V,
    ): Flow<V> =
        owners
            .owner(profile)
            .flatMapLatest { user -> user?.let { stored.map { all -> select(all, user) } } ?: flowOf(nothing) }
            .distinctUntilChanged()

    /** Asks for the user in the change, so what the user did before a sign-out is not written after it. */
    suspend fun update(
        profile: ProfileId,
        change: (T, user: String) -> T,
    ): Outcome<Unit> {
        var isSignedIn = true
        val written =
            save { all ->
                val user = ownerOf(profile)
                isSignedIn = user != null
                if (user == null) all else change(all, user)
            }
        return if (isSignedIn) written else Outcome.Failure(StackError.SignedOut)
    }

    /** Changes the file for all users. */
    suspend fun save(change: suspend (T) -> T): Outcome<Unit> = file.save(logger, content, change)

    suspend fun read(): Outcome<T> = file.data.read(logger, content)

    suspend fun ownerOf(profile: ProfileId): String? = owners.owner(profile).first()

    private companion object {
        /** A busy Keystore answers again after some seconds. */
        val RETRY = 5.seconds
    }
}

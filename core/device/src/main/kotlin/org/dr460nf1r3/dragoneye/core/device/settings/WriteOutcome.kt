package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private val KEYSTORE_PAUSE = 5.seconds

/** Writes the [change], or logs that the [content] was not saved. */
internal suspend fun <T> DataStore<T>.save(
    logger: Logger,
    content: String,
    change: suspend (T) -> T,
): Outcome<Unit> = outcomeOf(logger, content) { updateData { change(it) } }.then { Outcome.Success(Unit) }

/** The value at this moment, or a failure if the phone cannot read the [content]. */
internal suspend fun <T> Flow<T>.read(
    logger: Logger,
    content: String,
): Outcome<T> =
    try {
        Outcome.Success(first())
    } catch (exception: IOException) {
        logger.warn("The $content cannot be read", exception)
        Outcome.Failure(StackError.StorageFailed)
    }

/**
 * Gives the [empty] value while the phone cannot read the [content], and tries again until it can, because a busy
 * Keystore answers later.
 */
internal fun <T> Flow<T>.whenReadable(
    logger: Logger,
    content: String,
    empty: T,
): Flow<T> =
    retryWhen { cause, attempt ->
        if (cause is IOException) {
            if (attempt == 0L) logger.warn("The $content cannot be read", cause)
            emit(empty)
            delay(KEYSTORE_PAUSE)
        }
        cause is IOException
    }

/** A full disk is the usual reason for a [write] that fails. */
internal suspend fun <T> outcomeOf(
    logger: Logger,
    content: String,
    write: suspend () -> T,
): Outcome<T> =
    try {
        Outcome.Success(write())
    } catch (exception: IOException) {
        logger.warn("The $content were not written", exception)
        Outcome.Failure(StackError.StorageFailed)
    }

/** The same for the state of a [profile]. It writes nothing for one that is not in the [profiles]. */
internal suspend fun <T> DataStore<T>.saveOf(
    profile: ProfileId,
    profiles: ProfileStore,
    logger: Logger,
    content: String,
    change: (T) -> T,
): Outcome<Unit> {
    var isKnown = true
    val saved =
        save(logger, content) { stored ->
            isKnown = profiles.profiles.first().any { it.id == profile }
            if (isKnown) change(stored) else stored
        }
    return if (isKnown) saved else Outcome.Failure(StackError.StorageFailed)
}

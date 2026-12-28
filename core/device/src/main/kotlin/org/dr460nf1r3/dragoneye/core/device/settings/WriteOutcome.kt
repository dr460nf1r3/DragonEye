package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.IOException

/** Writes the [change], or logs that the [content] was not saved. A full disk is the usual reason. */
internal suspend fun <T> DataStore<T>.save(
    logger: Logger,
    content: String,
    change: suspend (T) -> T,
): Outcome<Unit> =
    try {
        updateData { change(it) }
        Outcome.Success(Unit)
    } catch (exception: IOException) {
        logger.warn("The $content were not saved", exception)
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

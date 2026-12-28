package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.io.IOException

/** Writes the [change], or logs that the [content] was not saved. */
internal suspend fun <T> DataStore<T>.save(
    logger: Logger,
    content: String,
    change: suspend (T) -> T,
): Outcome<Unit> = outcomeOf(logger, content) { updateData { change(it) } }.then { Outcome.Success(Unit) }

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

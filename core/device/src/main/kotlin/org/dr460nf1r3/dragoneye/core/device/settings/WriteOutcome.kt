package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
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

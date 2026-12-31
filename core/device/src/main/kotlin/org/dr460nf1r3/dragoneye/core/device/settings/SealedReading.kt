package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

// A busy Keystore answers again after some seconds.
private val RETRY = 5.seconds

/** The [content] of an encrypted file for a screen, which sees the [initial] value while the phone cannot read it. */
internal fun <T> DataStore<T>.orWhileUnreadable(
    initial: T,
    logger: Logger,
    content: String,
): Flow<T> =
    data.retryWhen { cause, attempt ->
        if (cause is IOException) {
            if (attempt == 0L) logger.warn("The $content cannot be read", cause)
            emit(initial)
            delay(RETRY)
        }
        cause is IOException
    }

package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.delay
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.sql.SQLException
import java.util.concurrent.ConcurrentSkipListSet
import kotlin.time.Duration

/** The work that the relay repeats until it stops. An error, for example of a full disk, does not end it. */
internal class RelayTasks(
    private val logger: Logger,
) {
    private val failures = ConcurrentSkipListSet<String>()

    /** The names of the tasks whose last run failed. */
    val failing: List<String>
        get() = failures.toList()

    /**
     * Only the first failure and the first success after it are news for the log. SQLite names a problem without a
     * value of the database, so the log gets its text.
     */
    suspend fun repeat(
        name: String,
        pause: Duration,
        work: suspend () -> Unit,
    ) {
        while (true) {
            isolated(work)
                .onSuccess { if (failures.remove(name)) logger.info("The task $name works again") }
                .onFailure { if (failures.add(name)) logger.warn("The task $name fails: ${reasonOf(it)}") }
            delay(pause)
        }
    }

    private fun reasonOf(failure: Throwable): String = (failure as? SQLException)?.message ?: failure.name
}

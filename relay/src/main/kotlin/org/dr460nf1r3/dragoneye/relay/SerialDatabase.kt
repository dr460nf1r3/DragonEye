package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.nio.file.Path
import java.sql.Connection

/** One connection to the [file]. A connection must have only one thread, so the [dispatcher] must have one. */
internal class SerialDatabase(
    file: Path,
    private val dispatcher: CoroutineDispatcher,
) : AutoCloseable {
    val connection: Connection = openDatabase(file)

    suspend fun <T> run(work: Connection.() -> T): T = withContext(dispatcher) { connection.work() }

    suspend fun <T> transaction(work: Connection.() -> T): T = run { transaction { work() } }

    override fun close() {
        connection.close()
    }
}

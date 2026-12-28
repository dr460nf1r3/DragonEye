package org.dr460nf1r3.dragoneye.testing.fakes.contract

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Instant

/** The server behind a [source], which the fake or Loki can be. */
interface LogServer {
    val source: LogSource
    val profile: Profile

    /** The UID of the data source. */
    val uid: String

    /** The largest limit that the server permits. */
    val maximum: Int

    /** Loki refuses lines that are much older or newer. */
    val now: Instant

    /** Stores the lines, and returns when a query can find them. */
    suspend fun store(lines: List<LogLine>)
}

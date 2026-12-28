package org.dr460nf1r3.dragoneye.core.wear

import java.time.Instant

/** The actions of the watch that the phone did. The log survives the end of the process. */
public interface ActionLog {
    /**
     * Keeps the [id] until the time [until]. False if the log has it already. It forgets what ended before [now].
     * Throws an `IOException` if the file does not work.
     */
    public suspend fun add(
        id: String,
        until: Instant,
        now: Instant,
    ): Boolean
}

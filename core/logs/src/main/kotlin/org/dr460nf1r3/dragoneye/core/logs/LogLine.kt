package org.dr460nf1r3.dragoneye.core.logs

import java.time.Instant

public data class LogLine(
    /** With nanoseconds. More than one line can have the same time. */
    val time: Instant,
    val text: String,
    val stream: LogStream,
    /** The structured metadata, which only a filter after the pipe can use. */
    val metadata: Map<String, String> = emptyMap(),
    /** The labels that a parser of the query made, for example `json`. */
    val parsed: Map<String, String> = emptyMap(),
)

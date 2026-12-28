package org.dr460nf1r3.dragoneye.core.logview

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import java.time.Instant
import java.time.ZoneOffset

/** A row shows no more of a line. */
internal const val SHOWN_CHARACTERS = 1_000

internal val NOON: Instant = Instant.parse("2026-12-27T12:00:05.007Z")
internal val SHOWN_TIME = ShownTime(now = NOON, zone = ZoneOffset.UTC)

internal val DETAILED_LINE =
    LogLine(
        time = NOON,
        text = """level=error msg="no space left on device" path=/var/lib/data retries=3""",
        stream = LogStream(mapOf("job" to "node", "instance" to "web-1:9100", "level" to "error")),
        metadata = mapOf("request_id" to "7f3a"),
        parsed = mapOf("status" to "500"),
    )

internal fun line(
    text: String,
    level: String? = null,
    time: Instant = NOON,
) = LogLine(time = time, text = text, stream = LogStream(listOfNotNull(level?.let { "level" to it }).toMap()))

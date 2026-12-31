package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogCapacity
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingLines
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import java.time.Duration

internal const val STREAM = """{job="nginx", host="web-1"}"""
internal val OPEN_LINE = surrounding("upstream timed out, status 504", level = "error", secondsAgo = 5)

internal val NEWER_LINES =
    listOf(
        surrounding("GET /api/orders 200 in 84 ms", level = "info", secondsAgo = 0),
        surrounding("upstream db-1 is reachable again", level = "info", secondsAgo = 2),
    )

internal val OLDER_LINES =
    listOf(
        OPEN_LINE,
        surrounding("retry 3 of 3 for db-1:5432", level = "warn", secondsAgo = 6),
        surrounding("retry 2 of 3 for db-1:5432", level = "warn", secondsAgo = 9),
        surrounding("connection to db-1:5432 lost", level = "warn", secondsAgo = 12),
        surrounding("GET /api/orders 200 in 91 ms", level = "info", secondsAgo = 20),
        surrounding("GET /health 200 in 2 ms", level = "info", secondsAgo = 22),
    )

/** Loki finds the level itself and has it in the metadata, so lines of all levels are in one stream. */
internal fun surrounding(
    text: String,
    level: String,
    secondsAgo: Long,
) = LogLine(
    time = LOGS_NOW.minusSeconds(secondsAgo),
    text = text,
    stream = LogStream(mapOf("job" to "nginx", "host" to "web-1")),
    metadata = mapOf("detected_level" to level),
)

internal fun surroundingState(result: SurroundingResult = SurroundingResult()) =
    SurroundingState(place = LinePlace("loki", OPEN_LINE), openedAt = LOGS_NOW, visit = "one", result = result)

internal fun surroundingLines(
    newer: List<LogLine> = NEWER_LINES,
    older: List<LogLine> = OLDER_LINES,
    hasMore: Boolean = true,
    isUntilNow: Boolean = true,
    capacity: LogCapacity = LogCapacity.HALF,
): SurroundingLines {
    val seam = OPEN_LINE.time.plusNanos(1)

    fun paging(
        lines: List<LogLine>,
        range: TimeRange,
        direction: Direction,
    ): LogPaging {
        val query =
            LogQuery(
                source = "loki",
                expression = STREAM,
                range = range,
                limit = lines.size.coerceAtLeast(1),
                direction = direction,
            )
        return LogPaging(query, capacity).with(LogPage(lines, limit = lines.size + if (hasMore) 0 else 1))
    }
    return SurroundingLines(
        place = LinePlace("loki", OPEN_LINE),
        selector = STREAM,
        newer = paging(newer, TimeRange(start = seam, end = seam + Duration.ofDays(7)), Direction.FORWARD),
        older = paging(older, TimeRange(start = seam - Duration.ofDays(7), end = seam), Direction.BACKWARD),
        isUntilNow = isUntilNow,
    )
}

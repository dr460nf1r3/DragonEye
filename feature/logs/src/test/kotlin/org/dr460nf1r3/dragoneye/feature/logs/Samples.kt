package org.dr460nf1r3.dragoneye.feature.logs

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.logs.logql.toBuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsState
import java.time.Duration

internal const val NGINX = """{job="nginx", host=~"web-1|web-2"} |= "GET" | status!="200""""

internal val JSON_LINE =
    sample(
        text = """{"msg":"upstream timed out","status":504,"request":{"path":"/api/orders","method":"GET"}}""",
        level = "error",
        secondsAgo = 5,
    ).copy(metadata = mapOf("trace_id" to "4bf92f3577b34da6a3ce929d0e0e4736"), parsed = mapOf("status" to "504"))

internal val LINES =
    listOf(
        JSON_LINE,
        sample(
            text = "level=warn msg=\"slow answer\" path=/api/orders duration=2.41s client=203.0.113.24",
            level = "warn",
            secondsAgo = 11,
        ),
        sample(text = "level=info msg=\"GET /health\" status=200 duration=1.2ms", level = "info", secondsAgo = 19),
        sample(
            text = "level=debug msg=\"the cache has no entry\" key=orders:1024:page:3",
            level = "debug",
            secondsAgo = 26,
        ),
        sample(text = "203.0.113.7 - - \"GET /robots.txt HTTP/1.1\" 404 153", level = null, secondsAgo = 40),
        sample(text = "level=info msg=\"GET /api/orders\" status=200 duration=88ms", level = "info", secondsAgo = 52),
        sample(
            text = "level=fatal msg=\"no space left on device\" path=/var/lib/nginx/body",
            level = "fatal",
            secondsAgo = 75,
        ),
        sample(text = "level=info msg=\"GET /\" status=200 duration=3.1ms", level = "info", secondsAgo = 90),
    )

internal fun sample(
    text: String,
    level: String?,
    secondsAgo: Long,
) = LogLine(
    time = LOGS_NOW.minusSeconds(secondsAgo).plusNanos(123_456_789),
    text = text,
    stream = LogStream(mapOf("job" to "nginx", "host" to "web-1") + listOfNotNull(level?.let { "level" to it })),
)

/** The answer of Loki with these [lines]. A full page has older lines behind it. */
internal fun answerOf(
    lines: List<LogLine> = LINES,
    expression: String = NGINX,
    isFullPage: Boolean = false,
): LogResult.Answer {
    val range = TimeRange(start = LOGS_NOW - Duration.ofHours(1), end = LOGS_NOW)
    val query = LogQuery(source = "loki", expression = expression, range = range, limit = lines.size)
    return answerOf(LogPaging(query).with(LogPage(lines, lines.size + if (isFullPage) 0 else 1)), query)
}

internal fun answerOf(
    paging: LogPaging,
    query: LogQuery,
) = LogResult.Answer(query = query, paging = paging, lines = paging.lines.withKeys(), number = 1)

internal fun openState(
    expression: String = NGINX,
    result: LogResult = LogResult(answerOf()),
    settings: LogSettings = LogSettings(),
    draft: LogDraft = LogDraft.forLink(LogSearch(expression)),
    live: LiveState = LiveState(),
) = LogsState.Open(
    draft = draft,
    builder = draft.expression.toBuilderQuery(),
    period = TimeRange(start = LOGS_NOW - Duration.ofHours(1), end = LOGS_NOW),
    ranAt = LOGS_NOW,
    result = result,
    live = live,
    settings = settings,
)

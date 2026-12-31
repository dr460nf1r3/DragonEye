package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.labelText
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage

internal class QueryLogs(
    private val logs: LogSource,
    private val numbers: NumberQuery,
    private val moments: Moments,
) : Tool<QueryLogs.Input>(
        ToolName.QUERY_LOGS,
        Input.serializer(),
        "Runs a LogQL query. A query for lines gives the newest lines of the period. A query for numbers such as " +
            "`sum by (level) (count_over_time({job=\"node\"}[5m]))` gives series, which show when something changed.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val window = TimeWindow(from = input.from, to = input.to)
        return if (resultOf(input.expression) == QueryResult.NUMBERS) {
            val query =
                ConsoleQuery(
                    expression = input.expression,
                    mode = input.kind.mode,
                    window = window,
                    language = QueryLanguage.LOGQL,
                )
            numbers.prepare(profile, query)
        } else {
            lines(profile, input, window)
        }
    }

    private fun lines(
        profile: Profile,
        input: Input,
        window: TimeWindow,
    ): PreparedCall {
        if (input.expression.isBlank()) fail("The expression is empty.")
        if (input.limit !in 1..AssistantLimits.LOG_LINES) fail("The limit is 1 to ${AssistantLimits.LOG_LINES}.")
        val query =
            LogQuery(
                source = profile.lokiUid ?: fail("The profile has no Loki."),
                expression = input.expression,
                range = moments.periodOf(window),
                limit = input.limit,
            )
        return PreparedCall(input.expression, StepTarget.Logs(input.expression, window)) {
            textOf(logs.lines(profile, query).first().orFail())
        }
    }

    // Each stream has a number, so a line does not repeat its labels.
    private fun textOf(page: LogPage): ToolAnswer {
        val streams = page.lines.map { it.stream }.distinct()
        val names = streams.mapIndexed { index, stream -> "Stream $index: ${labelText(stream.labels)}" }
        val listing =
            Listing<LogLine>(ResultSize.Unit.LINES, AssistantLimits.LOG_LINES) { line ->
                "${moments.text(line.time)} ${streams.indexOf(line.stream)} ${shortLine(line.text)}"
            }
        return listing.answer(
            entries = page.lines,
            notes = listOf(moments.note()) + names + "Each line has its time, its stream and its text. Newest first.",
            hasMore = !page.isLast,
        )
    }

    @Serializable
    data class Input(
        @Meaning("A LogQL expression with the labels that find_log_labels gives.")
        val expression: String,
        @Meaning(TIME_MEANING)
        val from: String = LAST_HOUR,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
        @Meaning("The most lines, 1 to 200. A query for numbers does not use it.")
        val limit: Int = LINES,
        @Meaning("Only for a query for numbers. $KIND_MEANING")
        val kind: NumberQuery.Kind = NumberQuery.Kind.RANGE,
    )

    private companion object {
        const val LINES = 100
    }
}

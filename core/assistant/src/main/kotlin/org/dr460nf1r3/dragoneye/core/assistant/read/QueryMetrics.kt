package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

internal class QueryMetrics(
    private val numbers: NumberQuery,
) : Tool<QueryMetrics.Input>(
        ToolName.QUERY_METRICS,
        Input.serializer(),
        "Runs a PromQL query. A result has at most 20 series with 60 points each and the minimum, maximum, mean and " +
            "last value, so aggregate if there can be more. `\$__rate_interval` is a fitting range for `rate`.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall =
        numbers
            .prepare(
                profile,
                ConsoleQuery(input.expression, input.kind.mode, TimeWindow(from = input.from, to = input.to)),
            )

    @Serializable
    data class Input(
        @Meaning("A PromQL expression with the names that find_metrics gives.")
        val expression: String,
        @Meaning(KIND_MEANING)
        val kind: NumberQuery.Kind = NumberQuery.Kind.RANGE,
        @Meaning(TIME_MEANING)
        val from: String = LAST_HOUR,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
    )
}

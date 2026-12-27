package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

private const val SERVER_ERROR = 500

/** Reads the answer to the queries [targets]. Grafana sorts the results by name, and the frames get the order back. */
internal class QueryAnswerParser(
    private val targets: List<Target>,
) {
    fun parse(response: ApiResponse): Outcome<PanelData> =
        decode<QueryAnswer>(response.body, subject = "The query answer").then { answer ->
            val results = answer.results
            when {
                results != null -> dataOf(results)
                response.isRefused -> Outcome.Failure(queryError(refusal(response)))
                else -> malformed("The query answer has no results")
            }
        }

    private fun dataOf(results: Map<String, QueryAnswer.Result>): Outcome<PanelData> {
        val errors = results.mapNotNull { (refId, result) -> result.error?.let { refId to it } }.toMap()
        if (errors.isNotEmpty() && errors.keys == results.keys) {
            val message = errors.values.distinct().joinToString("\n")
            return Outcome.Failure(queryError(StackError.Server(results.values.maxOf { it.status }, message)))
        }
        return targets.thenAll { resultOf(it, results[it.refId]?.frames.orEmpty().filter(FrameJson::hasFields)) }.then {
            Outcome.Success(PanelData(shownFrames(it), errors))
        }
    }

    // With a higher status, the data source has the problem, and the user cannot correct the query.
    private fun queryError(refusal: StackError.Server): StackError =
        refusal.message?.takeIf { refusal.status < SERVER_ERROR }?.let(StackError::QueryFailed) ?: refusal

    private fun resultOf(
        target: Target,
        answer: List<FrameJson>,
    ): Outcome<Result> =
        answer.thenAll { frameOf(target.refId, it) }.then { frames ->
            Outcome.Success(Result(target, isTable(target, answer), frames))
        }

    // Other data sources also have the format "table", but only Prometheus leaves the conversion to the client.
    private fun isTable(
        target: Target,
        answer: List<FrameJson>,
    ) = target.format == "table" && answer.isNotEmpty() && answer.all(FrameJson::isPrometheusSeries)

    // Grafana puts the tables last. A table panel shows the first frame.
    private fun shownFrames(results: List<Result>): List<Frame> {
        val all = results.flatMap { it.frames }
        val (tables, series) = results.partition { it.isTable }
        val named =
            series.flatMap { (target, _, frames) ->
                if (target.legend == AUTOMATIC_LEGEND) withAutomaticLegend(frames, all) else frames
            }
        return named +
            tables.map { (target, _, frames) ->
                labelTable(target.refId, frames, if (tables.size > 1) "Value #${target.refId}" else "Value")
            }
    }

    private data class Result(
        val target: Target,
        val isTable: Boolean,
        val frames: List<Frame>,
    )
}

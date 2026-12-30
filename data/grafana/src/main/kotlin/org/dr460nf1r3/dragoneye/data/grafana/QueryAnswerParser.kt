package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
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
            val shape = shapeOf(target, answer)
            Outcome
                .Success(
                    Result(target, shape, if (target.isNamedLater()) frames.map { it.copy(name = null) } else frames),
                )
        }

    // Loki puts its own legend into the names of the frames, and they would become a part of the automatic ones.
    private fun Target.isNamedLater() = loki != null && legend == AUTOMATIC_LEGEND

    // Other data sources also have these formats, but only Prometheus and Loki leave the conversion to the client. Of
    // the targets for Loki, only those of the query console have a format.
    private fun shapeOf(
        target: Target,
        answer: List<FrameJson>,
    ): Shape {
        val isFromPrometheus = answer.isNotEmpty() && answer.all(FrameJson::isPrometheusSeries)
        return when {
            isFromPrometheus && target.format == "table" -> Shape.TABLE
            target.loki != null && target.format == "table" && answer.areSeries() -> Shape.TABLE
            isFromPrometheus && target.format == "heatmap" && answer.none(FrameJson::isNativeHistogram) -> Shape.BUCKETS
            else -> Shape.SERIES
        }
    }

    // Grafana puts the tables after the series, and the buckets last. A table panel shows the first frame.
    private fun shownFrames(results: List<Result>): List<Frame> {
        val all = results.flatMap { it.frames }
        val named =
            results.groupBy(keySelector = { it.shape }) { result ->
                val (target, shape, frames) = result
                val isAutomatic = shape != Shape.TABLE && target.legend == AUTOMATIC_LEGEND
                val isMetric = if (target.loki == null) Field::isMetric else Field::isNumber
                if (isAutomatic) result.copy(frames = withAutomaticLegend(frames, all, isMetric)) else result
            }
        val tables = named[Shape.TABLE].orEmpty()
        return named[Shape.SERIES].orEmpty().flatMap { it.frames } +
            tables.map { (target, _, frames) ->
                labelTable(target.refId, frames, if (tables.size > 1) "Value #${target.refId}" else "Value")
            } +
            named[Shape.BUCKETS].orEmpty().flatMap { bucketTables(it.frames) }
    }

    private fun List<FrameJson>.areSeries() = isNotEmpty() && all(FrameJson::hasNumber)

    /** What the app makes of the series that Prometheus or Loki gives. */
    private enum class Shape { SERIES, TABLE, BUCKETS }

    private data class Result(
        val target: Target,
        val shape: Shape,
        val frames: List<Frame>,
    )
}

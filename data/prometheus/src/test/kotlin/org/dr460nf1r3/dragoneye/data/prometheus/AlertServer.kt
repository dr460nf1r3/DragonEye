package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp

private const val LOOKBACK = 300L

// The evaluations are not at a full step of the app.
private const val OFFSET = 3L
private val SELECTION =
    Regex("""(max_over_time\()?(ALERTS|ALERTS_FOR_STATE)\{alertname=~"([^"]*)"\}(?:\[([0-9]+)s\]\))?""")

/**
 * A Prometheus that evaluates its rules and answers the queries of the app from these samples, so a test only says
 * when an alert was active. All times are seconds. Its clock is [now], and the one of the phone can be another.
 */
internal class AlertServer(
    private val now: () -> Long,
) {
    val rules = mutableListOf<ServedRule>()
    val queries = mutableListOf<Map<String, String>>()

    val http =
        FakeAuthenticatedHttp { request ->
            val body = if (request.path.endsWith("/rules")) ruleAnswer() else answer(request)
            Outcome.Success(ApiResponse(200, body))
        }

    /** An alert of the [rule] is active in each of the [active] periods and fires after the waiting time. */
    data class ServedRule(
        val name: String,
        val interval: Long,
        val active: List<LongRange>,
        val wait: Long = 0,
    )

    data class Sample(
        val time: Long,
        val isFiring: Boolean,
        val began: Long,
    )

    private fun ruleAnswer(): String {
        val groups =
            rules.joinToString { rule ->
                val alerting =
                    """{"type": "alerting", "name": "${rule.name}", "query": "up == 0", "duration": ${rule.wait}}"""
                """{"name": "${rule.name}", "file": "f", "interval": ${rule.interval}, "rules": [$alerting]}"""
            }
        return """{"status": "success", "data": {"groups": [$groups]}}"""
    }

    private fun answer(request: ApiRequest): String {
        val fields = requireNotNull(request.body as? RequestContent.Form).fields.toMap()
        queries += fields
        val expression = fields.getValue("query")
        return if (request.path.endsWith("query_range")) {
            val (start, end, step) = listOf("start", "end", "step").map { fields.getValue(it).toLong() }
            val times = (start..end step step).toList()
            result(series(expression, times), "matrix") { samples -> """"values": [${samples.joinToString()}]""" }
        } else {
            val time = fields["time"]?.toLong() ?: now()
            result(series(expression, listOf(time)), "vector") { samples -> """"value": ${samples.single()}""" }
        }
    }

    // The first part of an "or" wins.
    private fun series(
        expression: String,
        times: List<Long>,
    ): Map<String, List<String>> {
        val parts =
            SELECTION.findAll(expression).flatMap { match ->
                val (_, metric, names, window) = match.destructured
                val states = if (metric == "ALERTS") listOf("pending", "firing") else listOf(null)
                rules.filter { it.name in names.split("|") }.flatMap { rule ->
                    states.map { state ->
                        val label = state?.let { """, "alertstate": "$it"""" }.orEmpty()
                        """{"alertname": "${rule.name}"$label}""" to rule.values(state, times, window)
                    }
                }
            }
        return parts
            .filter { it.second.isNotEmpty() }
            .toList()
            .reversed()
            .toMap()
    }

    // An alert without a state has the time of its start as its value.
    private fun ServedRule.values(
        state: String?,
        times: List<Long>,
        window: String,
    ): List<String> {
        val samples = samples(now()).filter { state == null || it.isFiring == (state == "firing") }
        return times.mapNotNull { time ->
            sampleAt(time, samples, window)?.let { """[$time, "${if (state == null) it.began else 1}"]""" }
        }
    }

    // Without a window, Prometheus gives the last sample unless a later evaluation ended the series.
    private fun ServedRule.sampleAt(
        time: Long,
        samples: List<Sample>,
        window: String,
    ): Sample? {
        val evaluation = (time.coerceAtMost(now()) - OFFSET).floorDiv(interval) * interval + OFFSET
        val lookback = (time - LOOKBACK).coerceAtLeast(evaluation - 1)
        val oldest = if (window.isEmpty()) lookback else time - window.toLong()
        return samples.lastOrNull { it.time > oldest && it.time <= time }
    }

    private fun result(
        series: Map<String, List<String>>,
        type: String,
        samples: (List<String>) -> String,
    ): String {
        val all = series.entries.joinToString { (metric, values) -> """{"metric": $metric, ${samples(values)}}""" }
        return """{"status": "success", "data": {"resultType": "$type", "result": [$all]}}"""
    }

    private fun ServedRule.samples(until: Long): List<Sample> =
        active.flatMap { period ->
            val evaluations = period.filter { it % interval == OFFSET && it <= until }
            evaluations.map { time ->
                val began = evaluations.first()
                Sample(time = time, isFiring = time - began >= wait, began = began)
            }
        }
}

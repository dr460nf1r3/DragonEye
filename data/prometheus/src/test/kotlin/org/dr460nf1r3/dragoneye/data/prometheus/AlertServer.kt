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
    Regex(
        """(ALERTS|ALERTS_FOR_STATE)\{alertname=~"([^"]*)"(,alertstate="firing")?\}""" +
            """(?:\[([0-9]+)s\](?: @ end\(\))?\))?( \+ 1)?""",
    )
private const val SORTED = "sort_desc("
private const val FILTER = " and ignoring(alertstate) "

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
        val limit = fields.getValue("limit").toInt()
        return if (request.path.endsWith("query_range")) {
            val (start, end, step) = listOf("start", "end", "step").map { fields.getValue(it).toLong() }
            val times = (start..end step step).toList()
            val (asked, filter) = expression.split(FILTER) + ""
            val kept = series(filter, listOf(end)).keys.map { it - "alertstate" }
            val found = series(asked, times).filterKeys { filter.isEmpty() || it - "alertstate" in kept }
            result(found, "matrix", limit) { samples -> """"values": [${samples.joinToString()}]""" }
        } else {
            val time = fields["time"]?.toLong() ?: now()
            val found = series(expression, listOf(time)).entries.map { it.toPair() }
            val sorted =
                if (expression.startsWith(SORTED)) found.sortedByDescending { it.second.single().value } else found
            result(sorted.toMap(), "vector", limit) { samples -> """"value": ${samples.single()}""" }
        }
    }

    // The first part of an "or" wins. The pending alerts come first, so only the query itself can save a firing one.
    private fun series(
        expression: String,
        times: List<Long>,
    ): Map<Map<String, String>, List<Value>> {
        val parts =
            SELECTION.findAll(expression).flatMap { match ->
                val (metric, names, firing, window, more) = match.destructured
                val all = if (firing.isEmpty()) listOf("pending", "firing") else listOf("firing")
                val states = if (metric == "ALERTS") all else listOf(null)
                val asked = names.split("|").toSet()
                states.flatMap { state ->
                    rules.filter { it.name in asked }.map { rule ->
                        val labels = listOfNotNull("alertname" to rule.name, state?.let { "alertstate" to it }).toMap()
                        val added = if (more.isEmpty()) 0 else 1
                        labels to rule.values(state, times, window).map { it.copy(value = it.value + added) }
                    }
                }
            }
        val found = linkedMapOf<Map<String, String>, List<Value>>()
        parts.filter { it.second.isNotEmpty() }.forEach { (labels, values) -> found.putIfAbsent(labels, values) }
        return found
    }

    // An alert without a state has the time of its start as its value.
    private fun ServedRule.values(
        state: String?,
        times: List<Long>,
        window: String,
    ): List<Value> {
        val samples = samples(now()).filter { state == null || it.isFiring == (state == "firing") }
        return times.mapNotNull { time ->
            sampleAt(time, samples, window)?.let { Value(time, if (state == null) it.began else 1) }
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
        series: Map<Map<String, String>, List<Value>>,
        type: String,
        limit: Int,
        samples: (List<Value>) -> String,
    ): String {
        val all =
            series.entries.take(limit).joinToString { (labels, values) ->
                val metric = labels.entries.joinToString { (name, value) -> """"$name": "$value"""" }
                """{"metric": {$metric}, ${samples(values)}}"""
            }
        return """{"status": "success", "data": {"resultType": "$type", "result": [$all]}}"""
    }

    private data class Value(
        val time: Long,
        val value: Long,
    ) {
        override fun toString() = """[$time, "$value"]"""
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

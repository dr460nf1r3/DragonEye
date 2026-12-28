package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.AlertStateSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRules
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.rule.nameMatcher
import java.time.Clock
import java.time.Duration
import java.time.Instant

internal const val MOST_SERIES = 500
private val LONGEST_REUSE = Duration.ofMinutes(1)
private val NO_STATES = AlertStates(byPanel = emptyMap(), isIncomplete = false)

/** Reads the series `ALERTS` and `ALERTS_FOR_STATE`, which Prometheus writes for its own rules. */
public class ProxyAlertStates(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
    private val clock: Clock,
) : AlertStateSource {
    private val lock = Mutex()
    private var known: Known? = null

    override suspend fun read(
        profile: Profile,
        request: AlertStateRequest,
    ): Outcome<AlertStates> =
        rulesOf(profile).then { known ->
            val charts =
                request.expressions.mapValues { known.rules.matching(it.value) }.filterValues { it.isNotEmpty() }
            if (charts.isEmpty()) {
                Outcome.Success(NO_STATES)
            } else {
                val used = charts.values.flatten()
                val steps = AlertSteps.forRequest(known.groups, used, request, clock.instant())
                series(PrometheusApi(http, threads, profile), used, steps).then {
                    Outcome.Success(it.statesFor(charts))
                }
            }
        }

    private suspend fun series(
        prometheus: PrometheusApi,
        rules: List<ChartRule>,
        steps: AlertSteps,
    ): Outcome<AlertSeries> =
        coroutineScope {
            val matcher = rules.nameMatcher()
            val starts = async { matrix(prometheus, "ALERTS_FOR_STATE{$matcher}", steps) }
            matrix(prometheus, "ALERTS{$matcher}", steps).then { states ->
                starts.await().then { Outcome.Success(AlertSeries(states, it, steps)) }
            }
        }

    private suspend fun matrix(
        prometheus: PrometheusApi,
        selector: String,
        steps: AlertSteps,
    ): Outcome<WireMatrix> {
        val expression = "max_over_time($selector[${steps.step.seconds}s])"
        val parameters = steps.parameters + listOf("query" to expression, "limit" to MOST_SERIES.toString())
        return prometheus.rangeQuery(parameters) { PrometheusAnswerParser.data(it, WireMatrix.serializer()) }
    }

    // The rules change seldom, and the answer can be large.
    private suspend fun rulesOf(profile: Profile): Outcome<Known> =
        lock.withLock {
            val now = clock.instant()
            val fresh = known?.takeIf { it.profile == profile && now < it.readAt + LONGEST_REUSE }
            fresh?.let { Outcome.Success(it) }
                ?: ProxyRuleSource(http, threads).withoutAlerts(profile).then { groups ->
                    Outcome.Success(Known(profile, now, groups).also { known = it })
                }
        }

    private data class Known(
        val profile: Profile,
        val readAt: Instant,
        val groups: List<RuleGroup>,
    ) {
        val rules = ChartRules(groups.flatMap { it.rules })
    }
}

package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.AlertStateSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRules
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

internal const val MOST_SERIES = 500
private val LONGEST_REUSE = 1.minutes.toJavaDuration()
private val NO_STATES = AlertStates(byPanel = emptyMap(), isIncomplete = false)

/** Reads the series `ALERTS` and `ALERTS_FOR_STATE`, which Prometheus writes for its own rules. */
@Singleton
public class ProxyAlertStates
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val threads: ParserThreads,
        private val clock: Clock,
        private val owners: ProfileOwners,
    ) : AlertStateSource,
        ProfileData {
        private val lock = Mutex()
        private val known = MutableStateFlow<Known?>(null)

        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> {
            known.update { last -> last?.takeUnless { it.profile.id == profile } }
            return Outcome.Success(Unit)
        }

        override suspend fun read(
            profile: Profile,
            request: AlertStateRequest,
        ): Outcome<AlertStates> =
            rulesOf(profile).then { known ->
                val charts =
                    request.expressions.mapValues { known.rules.matching(it.value) }.filterValues { it.isNotEmpty() }
                val now = clock.instant()
                if (charts.isEmpty() || request.range.start >= now) {
                    Outcome.Success(NO_STATES)
                } else {
                    val used = charts.values.flatten().distinctBy { it.rule }
                    val rules = used.groupBy { known.intervals.getValue(it.rule) }
                    val answer =
                        history(
                            prometheus = PrometheusApi(http, threads, profile),
                            rules = rules,
                            request = request,
                            now = now,
                        )
                    answer.then { Outcome.Success(it.statesFor(charts)) }
                }
            }

        // An alert can start between two queries. The one for the active alerts is the last one, or it seems to end.
        private suspend fun history(
            prometheus: PrometheusApi,
            rules: Map<Duration, List<ChartRule>>,
            request: AlertStateRequest,
            now: Instant,
        ): Outcome<AlertHistory> {
            val until = request.range.end.coerceAtMost(now)
            val byStep = rules.entries.groupBy({ AlertSteps.covering(it.key, request, until) }) { it.value }
            val found = mutableMapOf<Rule.Alerting, AlertSeries>()
            for ((steps, parts) in byStep) {
                val part = parts.flatten()
                when (val answer = series(prometheus, part, steps)) {
                    is Outcome.Failure -> return answer
                    is Outcome.Success -> found += part.associate { it.rule to answer.value }
                }
            }
            val active = ActiveAlerts.parametersFor(rules, request.range, now)
            return prometheus
                .query(active) { PrometheusAnswerParser.data(it, WireVector.serializer()) }
                .then { Outcome.Success(AlertHistory(ActiveAlerts(it), found)) }
        }

        // A cut answer can be without an alert that fires. The notice says what is missing, so a server that cannot
        // answer the second question does not hide the alerts of the first one.
        private suspend fun series(
            prometheus: PrometheusApi,
            rules: List<ChartRule>,
            steps: AlertSteps,
        ): Outcome<AlertSeries> {
            val expressions = AlertExpressions(rules)
            return prometheus.answer(expressions.history(steps.step), steps).then { all ->
                val firing =
                    if (all.isCut) prometheus.answer(expressions.firingHistory(steps.step), steps) else null
                Outcome.Success(AlertSeries(steps, all, firing = (firing as? Outcome.Success)?.value))
            }
        }

        private suspend fun PrometheusApi.answer(
            expressions: Pair<String, String>,
            steps: AlertSteps,
        ): Outcome<AlertSeries.Answer> =
            coroutineScope {
                val starts = async { matrix(expressions.second, steps) }
                matrix(expressions.first, steps).then { states ->
                    starts.await().then { Outcome.Success(AlertSeries.Answer(states, it)) }
                }
            }

        private suspend fun PrometheusApi.matrix(
            expression: String,
            steps: AlertSteps,
        ): Outcome<WireMatrix> {
            val parameters = steps.parameters + listOf("query" to expression, "limit" to MOST_SERIES.toString())
            return rangeQuery(parameters) { PrometheusAnswerParser.data(it, WireMatrix.serializer()) }
        }

        // The rules change seldom, and the answer can be large.
        private suspend fun rulesOf(profile: Profile): Outcome<Known> =
            lock.withLock {
                val now = clock.instant()
                val owner = owners.ownerOf(profile)
                val fresh =
                    known.value?.takeIf {
                        it.profile == profile && it.owner == owner && now < it.readAt + LONGEST_REUSE
                    }
                fresh?.let { Outcome.Success(it) }
                    ?: ProxyRuleSource(http, threads).withoutAlerts(profile).then { groups ->
                        val new = Known(profile = profile, owner = owner, readAt = now, groups = groups)
                        if (owner != null && owners.ownerOf(profile) == owner) known.value = new
                        Outcome.Success(new)
                    }
            }

        private data class Known(
            val profile: Profile,
            val owner: String?,
            val readAt: Instant,
            val groups: List<RuleGroup>,
        ) {
            val rules = ChartRules(groups.flatMap { it.rules })

            /** Two groups can have the same rule, and the slower one then decides. */
            val intervals: Map<Rule, Duration> =
                groups.sortedBy { it.interval }.flatMap { group -> group.rules.map { it to group.interval } }.toMap()
        }
    }

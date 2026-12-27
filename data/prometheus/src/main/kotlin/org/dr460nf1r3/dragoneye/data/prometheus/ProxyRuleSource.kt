package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource

public class ProxyRuleSource(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) : RuleSource {
    override suspend fun rules(profile: Profile): Outcome<List<RuleGroup>> = rules(profile, emptyList())

    /** The rules without their alerts, which are most of the answer when many alerts fire. */
    internal suspend fun withoutAlerts(profile: Profile): Outcome<List<RuleGroup>> =
        rules(profile, listOf("exclude_alerts" to "true"))

    private suspend fun rules(
        profile: Profile,
        query: List<Pair<String, String>>,
    ): Outcome<List<RuleGroup>> =
        PrometheusApi(http, threads, profile)
            .get("api/v1/rules", query, ::groupsIn)

    private fun groupsIn(answer: ApiResponse): Outcome<List<RuleGroup>> =
        PrometheusAnswerParser.data(answer, WireRules.serializer()).then { rules ->
            Outcome.Success(rules.groups.map { it.toGroup() })
        }
}

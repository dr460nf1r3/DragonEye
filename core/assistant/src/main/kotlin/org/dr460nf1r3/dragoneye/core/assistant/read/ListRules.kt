package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.query.rule.accepts

internal class ListRules(
    private val source: RuleSource,
) : Tool<ListRules.Input>(
        ToolName.LIST_RULES,
        Input.serializer(),
        "Lists the alerting and recording rules of Prometheus with their expression, state and last error.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val filter = RuleFilter(input.states, input.health, input.search)
        return PreparedCall((input.states + input.health + input.search).text(), StepTarget.Rules(input.search)) {
            val rules =
                source
                    .rules(profile)
                    .orFail()
                    .flatMap { it.rules }
                    .filter(filter::accepts)
            Listing(ResultSize.Unit.RULES, line = ::lineOf).answer(rules)
        }
    }

    private fun lineOf(rule: Rule): String {
        val state =
            when (rule) {
                is Rule.Alerting -> "alert ${rule.state}, waits ${rule.pendingPeriod.inWholeSeconds}s"
                is Rule.Recording -> "recording"
            }
        val error =
            rule.evaluation.lastError
                ?.let { " error=${shortLine(it)}" }
                .orEmpty()
        return "- ${shortLine(rule.name)} [$state] health=${rule.evaluation.health} " +
            "expression=${shortLine(rule.expression)}$error"
    }

    @Serializable
    data class Input(
        @Meaning("Only alerting rules with one of these states.")
        val states: Set<Rule.State> = emptySet(),
        @Meaning("Only rules whose last evaluation ended like this.")
        val health: Set<Rule.Health> = emptySet(),
        @Meaning("A part of the name, of the expression or of a label.")
        val search: String = "",
    )
}

internal fun Collection<Any>.text(): String = map { "$it" }.filter(String::isNotEmpty).joinToString()

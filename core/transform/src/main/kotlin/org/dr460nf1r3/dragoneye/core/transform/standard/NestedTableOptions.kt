package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.standard.GroupBy.Operation
import org.dr460nf1r3.dragoneye.core.transform.standard.NestedTableOptions.MatchedRule

/** The options of the transformation `groupToNestedTable`. An old dashboard has the [fields] instead of the [rules]. */
@Serializable
internal data class NestedTableOptions(
    val fields: Map<String, GroupBy.Rule> = emptyMap(),
    val rules: List<Rule>? = null,
) {
    @Serializable
    internal data class Rule(
        val matcher: JsonObject,
        val operation: Operation? = null,
        val aggregations: List<String> = emptyList(),
        @SerialName("keepNestedField") val isKept: Boolean = false,
    )

    internal class MatchedRule(
        val matcher: Matcher,
        operation: Operation?,
        aggregations: List<String>,
        isKept: Boolean,
    ) {
        val isGroup = operation == Operation.GROUP_BY
        val calculations = if (operation == Operation.AGGREGATE) aggregations else emptyList()
        val isInRows = !isGroup && (isKept || calculations.isEmpty())
    }
}

internal fun NestedTableOptions.matchedRules(): List<MatchedRule> =
    rules?.map { rule ->
        MatchedRule(
            matcher = fieldMatcherOf(rule.matcher),
            operation = rule.operation,
            aggregations = rule.aggregations,
            isKept = rule.isKept,
        )
    } ?: fields.map { (name, rule) ->
        MatchedRule(
            matcher = Matcher.ByName(name),
            operation = rule.operation,
            aggregations = rule.aggregations,
            isKept = false,
        )
    }

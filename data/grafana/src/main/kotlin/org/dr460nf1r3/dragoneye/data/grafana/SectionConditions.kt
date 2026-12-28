package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition.OnVariable.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions

private const val VALUE = "value"

private val COMPARISONS =
    mapOf(
        "equals" to Comparison.EQUALS,
        "notEquals" to Comparison.NOT_EQUALS,
        "matches" to Comparison.MATCHES,
        "notMatches" to Comparison.NOT_MATCHES,
    )

/** Null if there is no condition that the app knows. Only a panel has data for a condition on it. */
internal fun conditionsOf(
    owner: JsonObject,
    isPanel: Boolean,
): Conditions? {
    val group = owner.group("conditionalRendering").group("spec")
    val items = group.groups("items").mapNotNull { conditionOf(it.text("kind"), it.group("spec"), isPanel) }
    return if (items.isEmpty()) {
        null
    } else {
        Conditions(
            items = items,
            isEachNeeded = group.text("condition") != "or",
            isShownWhenMet = group.text("visibility") != "hide",
        )
    }
}

private fun conditionOf(
    kind: String?,
    spec: JsonObject,
    isPanel: Boolean,
): Condition? =
    when (kind) {
        "ConditionalRenderingVariable" -> onVariable(spec)
        "ConditionalRenderingData" -> spec.flag(VALUE)?.takeIf { isPanel }?.let(Condition::OnData)
        "ConditionalRenderingTimeRangeSize" -> spec.filledText(VALUE)?.let(Condition::OnTimeRange)
        else -> null
    }

private fun onVariable(spec: JsonObject): Condition? {
    val comparison = COMPARISONS[spec.text("operator")]
    val name = spec.filledText("variable")
    return if (comparison == null || name == null) {
        null
    } else {
        Condition.OnVariable(name = name, comparison = comparison, value = spec.text(VALUE).orEmpty())
    }
}

package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private const val SEPARATOR = "|"
private const val LABEL_SEPARATOR = ","
private const val GROUP = "groupBy"
private const val PARTS_OF_A_GROUP = 2
private const val PARTS_OF_A_FILTER = 3

// The signs that separate the parts of a filter, so a part cannot have them.
private val ESCAPES = listOf("|" to "__gfp__", "#" to "__gfh__", "," to "__gfc__")

/**
 * One filter in an address, in the form `label|operator|value`.
 *
 * Ported from `packages/scenes/src/variables/adhoc/AdHocFiltersVariableUrlSyncHandler.ts` and
 * `packages/scenes/src/variables/utils.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun filterAddress(filter: LabelFilter): String {
    val values = if (filter.operator.hasManyValues) filter.values else filter.values.take(1)
    return (listOf(filter.label, filter.operator.sign) + values).joinToString(SEPARATOR, transform = ::escape)
}

internal fun groupAddress(label: String): String = escape(label) + SEPARATOR + GROUP

/** The filters and the groups in the [texts] of an address. A text that is not a filter is left out. */
internal fun filtersIn(texts: List<String>): VariableValue.Filtered {
    val parts = texts.map { text -> text.substringBefore('#').split(SEPARATOR).map(::readPart) }
    return VariableValue.Filtered(
        filters = parts.mapNotNull(::filterOf),
        groups = parts.filter { it.size == PARTS_OF_A_GROUP && it.last() == GROUP }.map { it.first() },
    )
}

private fun filterOf(parts: List<String>): LabelFilter? =
    LabelFilter.Operator.entries
        .find { parts.size >= PARTS_OF_A_FILTER && it.sign == parts[1] }
        ?.run { LabelFilter(label = parts.first(), operator = this, values = parts.drop(2)).takeIf { it.isComplete } }

// Grafana can add the text that the user sees after a comma.
private fun readPart(text: String): String =
    ESCAPES.fold(text.substringBefore(LABEL_SEPARATOR)) { part, (sign, code) -> part.replace(code, newValue = sign) }

private fun escape(text: String): String =
    ESCAPES.fold(text) { part, (sign, code) -> part.replace(sign, newValue = code) }

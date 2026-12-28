package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

internal const val COST_FIELD = "value"

// The sum of all calls stays a number.
private const val HIGHEST_COST = 1e200
private const val LEVEL_FIELD = "level"
private const val OWN_FIELD = "self"
private const val NAME_FIELD = "label"

/** Ported from packages/grafana-flamegraph/src/FlameGraph/dataTransform.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun profileOf(frame: Frame): ProfileResult {
    val problem = problemOf(frame)
    if (problem != null) return problem
    val names =
        frame
            .columnOf(NAME_FIELD)
            ?.cells()
            .orEmpty()
            .map { it.plainText().orEmpty() }
    val later = frame.costs(total = "valueRight", own = "selfRight")
    return ProfileResult.Read(
        Profile(
            names = names,
            levels = levelsOf(frame.numbers(LEVEL_FIELD).orEmpty()),
            baseline = checkNotNull(frame.costs(total = COST_FIELD, own = OWN_FIELD)),
            comparison = later,
        ),
    )
}

private fun problemOf(frame: Frame): ProfileResult? {
    val missing = listOf(NAME_FIELD, LEVEL_FIELD, COST_FIELD, OWN_FIELD).find { frame.columnOf(it) == null }
    if (missing != null) return ProfileResult.MissingField(missing)
    return listOf(LEVEL_FIELD, COST_FIELD, OWN_FIELD)
        .find { frame.numbers(it) == null }
        ?.let { ProfileResult.NoNumbers(it) }
}

private fun Frame.costs(
    total: String,
    own: String,
): Costs? {
    val totals = numbers(total) ?: return null
    return numbers(own)?.let { Costs(total = totals.costs(), own = it.costs()) }
}

private fun List<Double?>.costs() =
    DoubleArray(size) { row -> this[row]?.takeIf { it.isFinite() && it > 0 }?.coerceAtMost(HIGHEST_COST) ?: 0.0 }

// Each call is at most one level below the call before it.
private fun levelsOf(numbers: List<Double?>): IntArray {
    var last = -1
    return IntArray(numbers.size) { row ->
        last = (numbers[row] ?: 0.0).toInt().coerceIn(minimumValue = 0, maximumValue = last + 1)
        last
    }
}

private fun Frame.columnOf(name: String): Column? = fields.find { it.name == name }?.column

private fun Frame.numbers(name: String): List<Double?>? = (columnOf(name) as? Column.Numbers)?.values

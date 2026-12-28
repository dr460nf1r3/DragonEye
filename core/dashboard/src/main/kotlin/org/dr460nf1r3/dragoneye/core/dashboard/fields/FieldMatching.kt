package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.METRIC_NAME
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

private const val OLD_VALUE_NAME = "Value"
private val TIME_NAMES = setOf("Time", "time")

/**
 * Whether an override or a transformation with this matcher changes the [field].
 * Ported from packages/grafana-data/src/transformations/matchers/nameMatcher.ts, fieldValueMatcher.ts,
 * fieldTypeMatcher.ts and simpleFieldMatcher.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun Matcher.matches(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): Boolean =
    when (this) {
        is Matcher.ByName -> field.hasName(setOf(name), frame, allFrames)
        is Matcher.ByNames -> field.hasName(names, frame, allFrames) != isExcluding
        is Matcher.ByRegexp -> DashboardRegex.parse(pattern)?.finds(sourceName(field, frame, allFrames)) == true
        is Matcher.ByType -> column == field.column.type
        is Matcher.ByTypes -> field.column.type in columns
        is Matcher.ByFrameRefId -> refId == frame.refId
        is Matcher.ByValue -> matches(field.column)
        is Matcher.AnyOf -> matchers.any { it.matches(field, frame, allFrames) }
        Matcher.First -> field === frame.fields.first()
        Matcher.FirstTime -> field === frame.fields.find { it.column is Column.Times }
    }

private fun DashboardRegex.finds(text: String) = regex.containsMatchIn(text)

private fun Field.hasName(
    names: Set<String>,
    frame: Frame,
    allFrames: List<Frame>,
): Boolean =
    name in names || sourceName(this, frame, allFrames) in names ||
        if (OLD_VALUE_NAME in names) labels[METRIC_NAME] == name else hasOldTimeName(names, frame, allFrames)

// A frame with a type has the names of today. In another one, "Time" and "time" stand for each other.
private fun Field.hasOldTimeName(
    names: Set<String>,
    frame: Frame,
    allFrames: List<Frame>,
): Boolean {
    val configured = TIME_NAMES intersect names
    if (configured.isEmpty() || frame.type != null || column !is Column.Times) return false
    val timeNames = frame.fields.associateWith { setOf(it.name, sourceName(it, frame, allFrames)) intersect TIME_NAMES }
    return when {
        timeNames.values.any { it.any(configured::contains) } -> false
        timeNames.values.all { it.isEmpty() } -> true
        else -> timeNames[this].orEmpty().isNotEmpty()
    }
}

private fun Matcher.ByValue.matches(column: Column): Boolean {
    val result = column.reduced(calculation)
    val number = (result as? CellValue.Number)?.value
    return if (result is CellValue.Flag) result.isTrue else comparison.holds(left = number, right = value)
}

// Grafana compares a missing value as text, so it is equal only to another missing one.
private fun Comparison.holds(
    left: Double?,
    right: Double?,
): Boolean =
    if (left == null || right == null) {
        when (this) {
            Comparison.EQUAL, Comparison.GREATER_OR_EQUAL, Comparison.LOWER_OR_EQUAL -> left == right
            Comparison.NOT_EQUAL -> left != right
            Comparison.GREATER, Comparison.LOWER -> false
        }
    } else {
        when (this) {
            Comparison.EQUAL -> left == right
            Comparison.NOT_EQUAL -> left != right
            Comparison.GREATER -> left > right
            Comparison.GREATER_OR_EQUAL -> left >= right
            Comparison.LOWER -> left < right
            Comparison.LOWER_OR_EQUAL -> left <= right
        }
    }

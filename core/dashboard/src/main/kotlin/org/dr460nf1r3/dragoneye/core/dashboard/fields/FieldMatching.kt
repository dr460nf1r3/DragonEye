package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

/** Whether an override or a transformation with this matcher changes the [field]. */
public fun Matcher.matches(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): Boolean =
    when (this) {
        is Matcher.ByName -> {
            name == sourceName(field, frame, allFrames) || name == field.name
        }

        is Matcher.ByRegexp -> {
            DashboardRegex.parse(pattern)?.run { regex.containsMatchIn(sourceName(field, frame, allFrames)) } == true
        }

        is Matcher.ByType -> {
            column == field.column.type()
        }

        is Matcher.ByFrameRefId -> {
            refId == frame.refId
        }
    }

private fun Column.type(): ColumnType? =
    when (this) {
        is Column.Times -> ColumnType.TIME
        is Column.Numbers -> ColumnType.NUMBER
        is Column.Texts -> ColumnType.STRING
        is Column.Booleans -> ColumnType.BOOLEAN
        is Column.Nested -> null
    }

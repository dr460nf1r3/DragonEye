package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class FilterByValue(
    val filters: List<Filter> = emptyList(),
    val type: Type = Type.INCLUDE,
    val match: Match = Match.ANY,
    val missingField: String? = null,
    val target: FilterTarget? = null,
) {
    val isMissingIgnored: Boolean get() = missingField == "ignore"

    @Serializable
    internal data class Filter(
        val fieldName: String = "",
        val field: Identity? = null,
        val config: Config,
    )

    /** The name of the source, which stays the same if a display name changes. */
    @Serializable
    internal data class Identity(
        val name: String,
        val labels: Map<String, String> = emptyMap(),
    )

    @Serializable
    internal data class Config(
        val id: String,
        val options: ValueFilterOptions = ValueFilterOptions(),
    )

    @Serializable
    internal enum class Type {
        @SerialName("include")
        INCLUDE,

        @SerialName("exclude")
        EXCLUDE,
    }

    @Serializable
    internal enum class Match {
        @SerialName("all")
        ALL,

        @SerialName("any")
        ANY,
    }
}

/**
 * Keeps or removes the rows whose values pass the filters. A filter for a field that a frame does not have never
 * passes, unless the options ignore such a filter.
 * Ported from packages/grafana-data/src/transformations/transformers/filterByValue.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val FILTER_BY_VALUE =
    stepWith<FilterByValue> { frames, _ ->
        frames.mapIndexed { index, frame ->
            when {
                filters.isEmpty() || target?.isFor(frame, index) == false -> frame
                target?.parentIndex != null -> withFilteredChildren(frame, target, target.parentIndex)
                else -> filtered(frame, frames)
            }
        }
    }

private fun FilterByValue.withFilteredChildren(
    frame: Frame,
    target: FilterTarget,
    parent: Int,
): Frame {
    if (!target.isForRow(frame, parent)) return frame
    val fields =
        frame.fields.map { field ->
            val column = field.column
            if (column is Column.Nested) field.copy(column = Column.Nested(filteredAt(column, parent))) else field
        }
    return frame.copy(fields = fields)
}

private fun FilterByValue.filteredAt(
    column: Column.Nested,
    parent: Int,
): List<List<Frame>?> =
    column.values.mapIndexed { row, children ->
        if (row == parent) children?.map { filtered(it, children) } else children
    }

private fun FilterByValue.filtered(
    frame: Frame,
    frames: List<Frame>,
): Frame {
    val tests = testsFor(frame, frames)
    return if (tests.isEmpty()) {
        frame
    } else {
        val isWanted = type == FilterByValue.Type.INCLUDE
        val rows =
            (0..<frame.rows).filter { row ->
                val isFound = if (match == FilterByValue.Match.ALL) tests.all { it(row) } else tests.any { it(row) }
                isFound == isWanted
            }
        frame.rowsAt(rows.toIntArray())
    }
}

private fun FilterByValue.testsFor(
    frame: Frame,
    frames: List<Frame>,
): List<RowTest> {
    val byName = frame.fields.associateBy { sourceName(it, frame, frames) }
    return filters.mapNotNull { filter ->
        val field = if (filter.field == null) byName[filter.fieldName] else frame.fields.find(filter.field::isNameOf)
        when {
            field != null -> valueFilterOf(filter.config.id, field.column, filter.config.options)
            isMissingIgnored -> null
            else -> { _ -> false }
        }
    }
}

private fun FilterByValue.Identity.isNameOf(field: Field) = field.name == name && field.labels == labels

package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.keys
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/** Makes a frame for each value of some fields. Grafana only does it with the first frame, and drops the others. */
internal val PARTITION_BY_VALUES: StepReader =
    stepWith<PartitionOptions> { frames, _ ->
        val matcher = Matcher.ByNames(fields)
        if (fields.isEmpty()) {
            frames
        } else {
            frames.take(1).flatMap { frame -> partitioned(frame, this) { matcher.matches(it, this, listOf(this)) } }
        }
    }

/**
 * A field that somebody gave a name would have the same name in each frame, and a panel could not tell them apart.
 * Each of them thus gets a name that also has the name of its frame or its labels.
 *
 * Ported from public/app/features/transformers/partitionByValues/partitionByValues.ts and
 * public/app/features/transformers/partitionByValues/partition.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun partitioned(
    frame: Frame,
    options: PartitionOptions = PartitionOptions(),
    isKey: Frame.(Field) -> Boolean,
): List<Frame> {
    val namesByGiven = frame.fields.mapNotNull { field -> field.givenName?.let { it to field.name } }.toMap()
    val renamed = frame.copy(fields = frame.fields.map(Field::namedAsGiven))
    val parts = parts(renamed, options, isKey)
    val namesakes = parts.distinctBy { it.name }.take(2)
    return parts.map { part ->
        val fields =
            part.fields.map { field ->
                val name = namesByGiven[field.name]
                if (name == null) {
                    field
                } else {
                    val shown = field.options.copy(displayName = sourceName(field, part, namesakes))
                    field.copy(name = name, options = shown)
                }
            }
        part.copy(fields = fields)
    }
}

private val Field.givenName: String? get() = (displayName ?: options.displayName)?.ifEmpty { null }

private fun Field.namedAsGiven(): Field =
    givenName?.let { copy(name = it, displayName = null, options = options.copy(displayName = null)) } ?: this

private fun parts(
    frame: Frame,
    options: PartitionOptions,
    isKey: Frame.(Field) -> Boolean,
): List<Frame> {
    val keys = frame.fields.filter { frame.isKey(it) }
    if (keys.isEmpty()) return listOf(frame)
    val keyNames = keys.mapTo(mutableSetOf()) { it.name }
    val kept = frame.copy(fields = frame.fields.filter { options.areFieldsKept || it.name !in keyNames })
    val groups = groupsOf(List(frame.rows) { it }, keys.map { it.column.keys })
    checkSize(rows = 1, columns = groups.size * kept.fields.size.coerceAtLeast(1))
    return groups.map { group ->
        val values = keys.map { it.name to it.column.cellAt(group.first()).plainText() }
        kept.rowsAt(group.toIntArray()).namedBy(values, options.naming)
    }
}

// The values of the first field decide the order of the groups, and then those of the next one.
private fun groupsOf(
    rows: List<Int>,
    keys: List<List<Any?>>,
): List<List<Int>> =
    if (keys.isEmpty()) {
        listOf(rows)
    } else {
        rows.groupBy(keys.first()::get).values.flatMap { groupsOf(it, keys.drop(1)) }
    }

// Grafana writes a missing name into the reference, and the filter of a later step can have it.
private fun Frame.namedBy(
    values: List<Pair<String, String?>>,
    naming: PartitionOptions.Naming,
): Frame =
    if (naming.areLabels) {
        val labels = values.associate { (name, value) -> name to (value ?: "null") }
        copy(refId = "$refId-${name ?: "undefined"}", fields = fields.map { it.copy(labels = it.labels + labels) })
    } else {
        val own =
            values.joinToString(naming.separator2) { (name, value) ->
                if (naming.isWithNames) "$name${naming.separator1}${value ?: "null"}" else value.orEmpty()
            }
        val full = if (naming.isAppended) listOfNotNull(name?.ifEmpty { null }, own).joinToString(" ") else own
        copy(refId = "$refId-$full", name = full)
    }

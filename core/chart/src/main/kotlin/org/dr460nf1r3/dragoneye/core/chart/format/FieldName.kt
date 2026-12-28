package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val DEFAULT_NAME = "Value"
private const val LABEL = "labels."
private val FIELD_REFERENCE = Regex("""\$\{__field\.([^\}]+)\}""")
private val SERIES_REFERENCE = Regex($$"""\$\{__series\.name\}|\$__series_name""")

/** The name that a legend shows. The dashboard can use the labels of the field in it. */
internal fun fieldName(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
    options: FieldOptions,
): String {
    val source = sourceName(field, frame, allFrames)
    val template = options.displayName.orEmpty()
    return if (template.isEmpty()) {
        source
    } else {
        template
            .replace(FIELD_REFERENCE) { match -> field.property(match.groupValues.last(), source) }
            .replace(SERIES_REFERENCE) { frame.name ?: source }
    }
}

/**
 * The name without the options of the dashboard, which is the one that an override refers to. The names of the frames
 * and the labels are only in it as far as they tell the fields apart.
 * Ported from packages/grafana-data/src/field/fieldState.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun sourceName(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): String {
    val given = field.displayName ?: field.name.takeIf { field.column is Column.Times && field.labels.isEmpty() }
    if (given != null) return given
    val frameName = frame.name?.takeIf { it.isNotEmpty() }
    val labels = field.labels.textIn(allFrames)
    val isUnnamed = labels.isEmpty() && field.name == DEFAULT_NAME
    val hasFrameName = isUnnamed || allFrames.distinctBy { it.name }.size > 1
    return listOfNotNull(
        frameName?.takeIf { hasFrameName },
        field.name.takeUnless { it == DEFAULT_NAME },
        labels,
    ).filter { it.isNotEmpty() }
        .joinToString(" ")
        .ifEmpty { field.name.ifEmpty { DEFAULT_NAME } }
        .let { if (it == field.name) uniqueName(field, frame) else it }
}

// If all fields have the same single label, its name says nothing.
private fun Map<String, String>.textIn(allFrames: List<Frame>): String {
    val labelNames = allFrames.flatMap { it.fields }.flatMap { it.labels.keys }.toSet()
    return if (labelNames.size == 1) this[labelNames.single()].orEmpty() else asSelector()
}

private fun Map<String, String>.asSelector(): String =
    if (isEmpty()) {
        ""
    } else {
        toSortedMap().entries.joinToString(prefix = "{", postfix = "}") { (name, value) -> "$name=\"$value\"" }
    }

private fun uniqueName(
    field: Field,
    frame: Frame,
): String {
    val sameName = frame.fields.filter { it.name == field.name }
    return if (sameName.size > 1) "${field.name} ${sameName.indexOfFirst { it === field } + 1}" else field.name
}

private fun Field.property(
    path: String,
    source: String,
): String =
    when {
        path == "name" -> name
        path == "displayName" -> source
        path.startsWith(LABEL) -> labels[path.removePrefix(LABEL).trim('"')].orEmpty()
        else -> ""
    }

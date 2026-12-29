package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val ALL_LABEL_VALUES = "__values"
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
            .replace(FIELD_REFERENCE) { field.property(it.path(), source) }
            .replace(SERIES_REFERENCE) { frame.name ?: source }
    }
}

private fun MatchResult.path(): List<String> = groupValues.last().split('.', limit = 2)

/**
 * What a name or a link can say about the field.
 * Ported from packages/scenes/src/variables/macros/templateProxies.ts of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun Field.property(
    path: List<String>,
    source: String,
): String =
    when (path.first()) {
        "name" -> name
        "displayName" -> source
        "labels", "formattedLabels" -> labelText(path.drop(1).joinToString(".").trim('"'))
        else -> ""
    }

private fun Field.labelText(label: String): String =
    when (label) {
        "" -> labels.entries.joinToString { (name, value) -> "$name=\"$value\"" }
        ALL_LABEL_VALUES -> labels.values.sorted().joinToString()
        else -> labels[label].orEmpty()
    }

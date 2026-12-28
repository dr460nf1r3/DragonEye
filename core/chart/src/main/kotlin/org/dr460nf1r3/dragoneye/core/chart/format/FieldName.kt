package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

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

internal fun Field.property(
    path: String,
    source: String,
): String =
    when {
        path == "name" -> name
        path == "displayName" -> source
        path.startsWith(LABEL) -> labels[path.removePrefix(LABEL).trim('"')].orEmpty()
        else -> ""
    }

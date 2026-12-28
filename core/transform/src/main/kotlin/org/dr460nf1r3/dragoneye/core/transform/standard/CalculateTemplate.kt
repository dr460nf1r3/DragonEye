package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows
import java.time.ZoneId

private val REFERENCE =
    Regex("""\$\{__data\.fields(?:\.([A-Za-z0-9_]+)|\["((?:[^"\\]|\\.)*)"\]|\['((?:[^'\\]|\\.)*)'\])\}""")
private val ESCAPED = Regex("""\\(.)""")

/**
 * Writes a text for each row. The [zone] is that of the panel.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.Template.values(
    frames: List<Frame>,
    zone: ZoneId,
): ValueSource {
    val names = REFERENCE.findAll(template).map(::fieldNameOf).toList()
    val texts = template.split(REFERENCE)
    val nameOf = sourceNamesOf(frames)
    val shown = frames.flatMap { frame -> frame.fields.map { nameOf(it, frame) } }.toSet()
    return { frame ->
        val fields =
            names.map { name ->
                frame.fields.find { (if (name in shown) nameOf(it, frame) else it.name) == name }
            }
        if (names.isNotEmpty() &&
            fields.all { it == null }
        ) {
            null
        } else {
            filled(texts = texts, fields = fields, rows = frame.rows, zone = zone)
        }
    }
}

private fun fieldNameOf(reference: MatchResult): String {
    val (word, first, second) = reference.destructured
    return word.ifEmpty { (first + second).replace(ESCAPED, "$1") }
}

private fun CalculateOptions.Template.filled(
    texts: List<String>,
    fields: List<Field?>,
    rows: Int,
    zone: ZoneId,
): Column {
    val writers = fields.map { field -> field?.let { TemplateValue(it, decimals, zone) } }
    return Column.Texts(
        List(rows) { row ->
            buildString {
                append(texts.first())
                writers.forEachIndexed { index, writer ->
                    append(writer?.textOf(row).orEmpty())
                    append(texts[index + 1])
                }
            }
        },
    )
}

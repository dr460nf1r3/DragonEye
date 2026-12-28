package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith
import java.util.Locale

/**
 * Writes the texts of one field in another form.
 * Ported from packages/grafana-data/src/transformations/transformers/formatString.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class TextOptions(
    val stringField: String = "",
    val outputFormat: String = "Upper Case",
    val substringStart: Int = 0,
    val substringEnd: Int = Int.MAX_VALUE,
)

private typealias TextForm = TextOptions.(String) -> String

private val FORMS: Map<String, TextForm> =
    mapOf(
        "Upper Case" to { it.uppercase(Locale.ROOT) },
        "Lower Case" to { it.lowercase(Locale.ROOT) },
        "Sentence Case" to { it.capitalized() },
        "Title Case" to { it.capitalizedWords().joinToString(" ") },
        "Pascal Case" to { it.capitalizedWords().joinToString("") },
        "Camel Case" to { it.capitalizedWords().joinToString("").replaceFirstChar(Char::lowercase) },
        "Snake Case" to { it.lowercase(Locale.ROOT).replace(oldChar = ' ', newChar = '_') },
        "Kebab Case" to { it.lowercase(Locale.ROOT).replace(oldChar = ' ', newChar = '-') },
        "Trim" to { it.trim() },
        "Substring" to { part(it) },
    )

internal val FORMAT_STRING: StepReader =
    stepWith<TextOptions> { frames, _ ->
        val matcher = Matcher.ByName(stringField)
        val form = FORMS[outputFormat]
        frames.withChanged(matcher) { it.copy(column = written(it.column, form)) }
    }

private fun TextOptions.written(
    column: Column,
    form: TextForm?,
): Column = Column.Texts(column.cells().map { cell -> cell.plainText()?.let { form?.invoke(this, it) } })

private fun String.capitalized() = replaceFirstChar { it.uppercase(Locale.ROOT) }

private fun String.capitalizedWords() = split(' ').map { it.lowercase(Locale.ROOT).capitalized() }

// A start behind the end stands for the other one, as in JavaScript.
private fun TextOptions.part(text: String): String {
    val start = substringStart.coerceIn(0..text.length)
    val end = substringEnd.coerceIn(0..text.length)
    return if (start < end) text.substring(start..<end) else text.substring(end..<start)
}

package org.dr460nf1r3.dragoneye.core.chart.data

private val PLAIN_NUMBER = Regex("""[-+]?[0-9]+(\.[0-9]+)?([eE][-+]?[0-9]+)?""")

// A spreadsheet also reads the wide signs of an East Asian keyboard as the start of a formula.
private const val FORMULA_STARTS = "=+-@\t\r\n＝＋－＠"

// A spreadsheet can also have a semicolon or a tab between its values.
private const val SEPARATORS = ",;\t\r\n"
private const val QUOTE = '"'
internal const val CSV_LINE_END = "\r\n"

/**
 * One line of a CSV file as in RFC 4180. A text that a spreadsheet would run as a formula starts with an apostrophe,
 * but a number keeps its sign.
 */
internal fun csvLine(values: List<String>): String =
    values.joinToString(separator = ",", postfix = CSV_LINE_END) { it.withoutFormula().quoted() }

private fun String.withoutFormula(): String =
    if (firstOrNull()?.let(FORMULA_STARTS::contains) == true && !PLAIN_NUMBER.matches(this)) "'$this" else this

private fun String.quoted(): String =
    if (any { it == QUOTE || it in SEPARATORS } || trim() != this) {
        QUOTE + replace(oldValue = "$QUOTE", newValue = "$QUOTE$QUOTE") + QUOTE
    } else {
        this
    }

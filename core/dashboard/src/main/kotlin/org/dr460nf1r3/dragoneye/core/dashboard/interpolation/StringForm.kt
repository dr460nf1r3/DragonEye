package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private val LINE_ENDS = mapOf('\n' to """\n""", '\r' to """\r""")
private val OTHER_QUOTES = mapOf('\'' to """\x27""", '`' to """\x60""") + LINE_ENDS

/**
 * How a string of a query ends. Grafana leaves some of these signs in a value, which then changes the query. PromQL and
 * LogQL read the codes, so the value itself stays the same.
 */
internal enum class StringForm(
    private val codes: Map<Char, String>,
    /** The codes for a text that already has the escapes of Grafana. */
    private val missing: Map<String, String>,
) {
    /** Between `"`, and outside of a string. */
    QUOTED(mapOf('\\' to """\\""", '"' to """\"""") + OTHER_QUOTES, OTHER_QUOTES.mapKeys { "${it.key}" }),

    /** Between `'`, where PromQL refuses the escape `\"`. */
    SINGLE(
        mapOf('\\' to """\\""", '"' to """\x22""") + OTHER_QUOTES,
        mapOf("""\"""" to """\x22""") + OTHER_QUOTES.mapKeys { "${it.key}" },
    ),

    /** Between backticks. There are no escapes, so only a regular expression still finds a backtick. */
    RAW(mapOf('`' to """\x60"""), mapOf("`" to """\x60""")),

    SQL_SINGLE(mapOf('\\' to """\\""", '\'' to "''"), emptyMap()),
    SQL_DOUBLE(mapOf('\\' to """\\""", '"' to "\"\""), emptyMap()),

    /** The name of a table or a column between backticks. */
    SQL_NAME(mapOf('`' to "``"), emptyMap()),
    ;

    val hasEscapes: Boolean get() = '\\' in codes

    /** The [text] already has the escapes that Grafana makes. */
    fun protect(text: String): String =
        missing.entries.fold(text) { result, (sign, code) -> result.replace(sign, newValue = code) }

    /** The [text] as a string of the query, which then means exactly this text. */
    fun escape(text: String): String = text.map { codes[it] ?: "$it" }.joinToString("")
}

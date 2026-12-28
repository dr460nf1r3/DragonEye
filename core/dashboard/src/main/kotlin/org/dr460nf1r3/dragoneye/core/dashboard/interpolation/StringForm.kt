package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private val CODES = mapOf("'" to """\x27""", "`" to """\x60""", "\n" to """\n""", "\r" to """\r""")

/**
 * How a string of PromQL or LogQL ends. Grafana leaves some of these signs in a value, which then changes the query.
 * Both languages read the codes, so the value itself stays the same.
 */
internal enum class StringForm(
    private val codes: Map<String, String>,
) {
    /** Between `"`, and outside of a string. */
    QUOTED(CODES),

    /** Between `'`, where PromQL refuses the escape `\"`. */
    SINGLE(mapOf("""\"""" to """\x22""") + CODES),

    /** Between backticks. There are no escapes, so only a regular expression still finds a backtick. */
    RAW(mapOf("`" to """\x60""")),
    ;

    /** The [text] already has the escapes that Grafana makes. */
    fun protect(text: String): String =
        codes.entries.fold(text) { result, (sign, code) -> result.replace(sign, newValue = code) }
}

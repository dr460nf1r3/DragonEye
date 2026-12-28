package org.dr460nf1r3.dragoneye.core.alerts

private val PATTERN_SIGN = Regex("""[\\^$*+?.()|\[\]\{\}]""")

/** The regular expression of a matcher that accepts each of the [values] and no other value. */
public fun patternOfAny(values: List<String>): String =
    values.joinToString("|") { value -> PATTERN_SIGN.replace(value) { sign -> "\\${sign.value}" } }

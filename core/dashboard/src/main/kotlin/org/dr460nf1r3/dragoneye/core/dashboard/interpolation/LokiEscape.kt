package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val BACKSLASH = """\"""
private const val ESCAPED_BACKSLASH = """\\\\"""
private val PATTERN_SIGN = Regex("""[$^*\{\}\[\]+?.()|]""")

/**
 * The value of a variable for a LogQL expression. The value of a variable with one choice stays as it is, because it
 * can also be in a line filter.
 * Ported from interpolateQueryExpr in src/datasource.ts of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal fun lokiText(value: ReferencedValue): String =
    if (value.isPattern) {
        value.values.joinToString("|", transform = ::escapeLokiPattern)
    } else {
        value.values
            .joinToString(",")
    }

// The pattern is in a string of the expression, so each backslash of the pattern needs one for the string.
private fun escapeLokiPattern(value: String): String =
    PATTERN_SIGN.replace(value.replace(BACKSLASH, newValue = ESCAPED_BACKSLASH)) { sign -> """\\""" + sign.value }

package org.dr460nf1r3.dragoneye.core.chart.format

private val INVISIBLE =
    Regex(
        "<(script|style|iframe)(?![a-zA-Z0-9_]).*?(</\\1>|$)",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

/** The parser of Android removes the tags but keeps what is in them, for example the code of a script. */
internal fun String.withoutInvisibleParts(): String = replace(INVISIBLE, "")

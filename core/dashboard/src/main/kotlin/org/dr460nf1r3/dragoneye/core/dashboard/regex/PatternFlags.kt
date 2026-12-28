package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** The flags that Grafana permits after the last slash. */
internal data class PatternFlags(
    val isGlobal: Boolean,
    val isIgnoringCase: Boolean,
    val isMultiline: Boolean,
    /** The next place must start at the end of the last one. */
    val isSticky: Boolean,
    val hasDotForLineEnds: Boolean,
)

internal fun flagsOf(text: String): PatternFlags =
    PatternFlags(
        isGlobal = 'g' in text,
        isIgnoringCase = 'i' in text,
        isMultiline = 'm' in text,
        isSticky = 'y' in text,
        hasDotForLineEnds = 's' in text,
    )

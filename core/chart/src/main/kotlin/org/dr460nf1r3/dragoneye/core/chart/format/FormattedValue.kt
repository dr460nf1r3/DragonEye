package org.dr460nf1r3.dragoneye.core.chart.format

/** The parts of a formatted value, because a large value shows its unit smaller than its number. */
internal data class FormattedValue(
    val text: String,
    val suffix: String = "",
    val prefix: String = "",
)

internal fun FormattedValue.asText(): String = prefix + text + suffix

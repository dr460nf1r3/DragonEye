package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/**
 * What a panel shows for one value. The [severity] is null if the dashboard gives the value no meaning. The [share] is
 * the place of the value between the lowest and the highest one, which are 0 and 1.
 * The [ramp] is null if the place has no influence on the colour.
 */
internal data class DisplayText(
    val value: FormattedValue,
    val severity: Severity?,
    val share: Double = 0.0,
    val ramp: RampStyle? = null,
)

internal val DisplayText.text: String get() = value.asText()

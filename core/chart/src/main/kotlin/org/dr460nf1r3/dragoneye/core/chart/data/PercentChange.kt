package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.PercentChange.Direction
import org.dr460nf1r3.dragoneye.core.chart.format.numberText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduce
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.PercentChangeColor
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import java.math.BigDecimal
import java.math.MathContext

private val THREE_DIGITS = MathContext(3)

/** How much the series changed from its first to its last value. The [severity] is null for the colour of the value. */
internal data class PercentChange(
    val text: String,
    val direction: Direction,
    val severity: Severity?,
) {
    enum class Direction(
        val arrow: String,
    ) {
        UP("\u2191\u00a0"),
        DOWN("\u2193\u00a0"),
        NONE(""),
    }
}

/**
 * Null if the series has no first value, or if that is zero and has no percentage.
 * Ported from packages/grafana-ui/src/components/BigValue/PercentChange.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal fun ReducedValue.percentChange(color: PercentChangeColor): PercentChange? =
    reduce(samples.map { it.value }, Calculation.Standard.DIFFERENCE_PERCENT)?.takeIf(Double::isFinite)?.let { change ->
        PercentChange(
            text = numberText(BigDecimal(change).round(THREE_DIGITS).toDouble()) + "%",
            direction =
                when {
                    change > 0 -> Direction.UP
                    change < 0 -> Direction.DOWN
                    else -> Direction.NONE
                },
            severity =
                when {
                    color == PercentChangeColor.SAME_AS_VALUE -> null
                    change == 0.0 -> Severity.NEUTRAL
                    isGood(change, color) -> Severity.OK
                    else -> Severity.CRITICAL
                },
        )
    }

private fun isGood(
    change: Double,
    color: PercentChangeColor,
): Boolean = if (color == PercentChangeColor.STANDARD) change > 0 else change < 0

/** The arrow says the direction without a colour. */
internal val PercentChange.shownText: String get() = direction.arrow + text

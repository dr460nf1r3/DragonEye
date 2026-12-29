package org.dr460nf1r3.dragoneye.core.dashboard.geo

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

private const val HALF_TURN = 180.0
private const val QUARTER_TURN = 90.0

// The map is then a square.
private const val LAST_LATITUDE = 85.05112878

/** The projection of the maps of Grafana. Both axes go from 0 to 1, and north is at the top. */
public object Mercator {
    public fun xOf(longitude: Double): Double = longitude / (2 * HALF_TURN) + 1.0 / 2

    /** The poles are infinitely far away, so a place near to them is at the edge. */
    public fun yOf(latitude: Double): Double {
        val angle = Math.toRadians(latitude.coerceIn(minimumValue = -LAST_LATITUDE, maximumValue = LAST_LATITUDE))
        return (1 - ln(tan(angle / 2 + Math.toRadians(QUARTER_TURN / 2))) / PI) / 2
    }

    public fun latitudeOf(y: Double): Double = Math.toDegrees(atan(sinh(PI * (1 - 2 * y))))
}

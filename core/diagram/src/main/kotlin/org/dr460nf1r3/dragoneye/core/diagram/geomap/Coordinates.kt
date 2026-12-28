package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.content.res.Resources
import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.diagram.R
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private const val MOST_DECIMALS = 4

/** The texts of a place on the earth. */
internal class Coordinates(
    private val words: Resources,
    locale: Locale,
) {
    private val numbers = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = MOST_DECIMALS }

    fun longitude(degrees: Double): String = side(degrees, below = R.string.diagram_west, above = R.string.diagram_east)

    fun latitude(degrees: Double): String =
        side(degrees, below = R.string.diagram_south, above = R.string.diagram_north)

    fun textOf(point: GeoPoint): String = "${latitude(point.latitude)}, ${longitude(point.longitude)}"

    private fun side(
        degrees: Double,
        @StringRes below: Int,
        @StringRes above: Int,
    ): String {
        val number = numbers.format(abs(degrees))
        return when {
            degrees < 0 -> words.getString(below, number)
            degrees > 0 -> words.getString(above, number)
            else -> "$number°"
        }
    }
}

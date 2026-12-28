package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.BucketSide

/** Buckets with [names] are at the places 0, 1, 2 and so on. The [side] says which limit a name is. */
internal class BucketNames(
    private val names: List<String>,
    private val side: BucketSide,
    /** The lower limit of the first bucket, which no name gives. */
    private val lowest: String?,
) {
    /** The values on the axis that have a label. */
    val ticks: List<Pair<Double, String>> =
        names.mapIndexed { index, name -> index.toDouble() to name }.let { named ->
            if (side == BucketSide.BELOW && lowest != null) listOf(-1.0 to lowest) + named else named
        }

    /** The names of the lower and of the upper limit. A name that stands for the whole bucket is both. */
    fun limitsOf(cell: HeatmapCell): Pair<String, String> =
        when (side) {
            BucketSide.AROUND -> nameOf((cell.low + cell.high) / 2).let { it to it }
            BucketSide.BELOW, BucketSide.ABOVE -> nameOf(cell.low) to nameOf(cell.high)
        }

    fun textOf(cell: HeatmapCell): String =
        limitsOf(cell).run { listOf(first, second).filter(String::isNotEmpty).distinct().joinToString(" – ") }

    private fun nameOf(place: Double): String {
        val index = Math.round(place).toInt()
        return if (index < 0) lowest.orEmpty() else names.getOrElse(index) { "" }
    }
}

package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.BucketSide
import org.dr460nf1r3.dragoneye.core.chart.math.bucketLimits
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale

/** The fields of a frame that has a row for each cell. */
internal class HeatmapTable private constructor(
    private val times: List<Long?>,
    private val timeSide: BucketSide,
    /** The lower limit, or another place of the bucket if there is no [upper] limit. */
    val limits: Field,
    val upper: Field?,
    val counts: Field,
) {
    /** On which side of its limit a bucket is. */
    val side: BucketSide = sideOf(limits.name)

    /**
     * The cells that have both limits and a count, for each time. A column has the smallest distance between two times,
     * because a time without values can have no rows. A single time has the length [single].
     */
    fun columns(
        scale: Scale,
        single: Long,
    ): List<HeatmapColumn> {
        val values = limits.numbers()
        val cells = if (upper == null) cellsBetween(values, scale) else cellsOf(lows = values, highs = upper.numbers())
        val rows =
            times.indices
                .filter { times[it] != null }
                .groupBy { times[it] ?: 0 }
                .toSortedMap()
        val size = rows.keys.zipWithNext { time, next -> next - time }.minOrNull() ?: single
        return rows.map { (time, members) ->
            HeatmapColumn(
                time = timeSide.around(time, size),
                cells = members.mapNotNull(cells::get).sortedBy { it.low },
            )
        }
    }

    private fun cellsOf(
        lows: List<Double?>,
        highs: List<Double?>,
    ): List<HeatmapCell?> {
        val numbers = counts.numbers()
        return lows.indices.map { row ->
            val low = lows[row]
            val high = highs[row]
            val count = numbers[row]
            val isComplete = low != null && high != null && count != null && !count.isNaN()
            if (isComplete && low < high &&
                (high - low).isFinite()
            ) {
                HeatmapCell(low = low, high = high, count = count, row = row)
            } else {
                null
            }
        }
    }

    private fun cellsBetween(
        values: List<Double?>,
        scale: Scale,
    ): List<HeatmapCell?> {
        val known =
            values
                .asSequence()
                .filterNotNull()
                .filter(Double::isFinite)
                .distinct()
                .sorted()
                .toList()
        val ends = if (known.isEmpty()) emptyMap() else known.zip(bucketLimits(known, side, scale)).toMap()
        return cellsOf(lows = values.map { ends[it]?.first }, highs = values.map { ends[it]?.second })
    }

    companion object {
        private const val UPPER = "yMax"
        private val LIMITS = setOf("y", "yMin", UPPER)

        /** Null if the frame does not have a time, a limit and a count. */
        fun from(frame: Frame): HeatmapTable? {
            val fields = frame.fields
            val time = fields.firstOrNull { it.column is Column.Times }
            val numbers = fields.filter { it.column is Column.Numbers }
            val (limits, others) = numbers.partition { it.name in LIMITS }
            val lower = limits.firstOrNull { it.name != UPPER } ?: limits.firstOrNull()
            val counts = others.firstOrNull()
            return if (time == null || lower == null || counts == null) {
                null
            } else {
                HeatmapTable(
                    times = (time.column as Column.Times).epochMilliseconds,
                    timeSide = sideOf(time.name),
                    limits = lower,
                    upper = limits.firstOrNull { it.name == UPPER && it !== lower },
                    counts = counts,
                )
            }
        }

        fun sideOf(name: String): BucketSide =
            when {
                name.endsWith("Max") -> BucketSide.BELOW
                name.endsWith("Min") -> BucketSide.ABOVE
                else -> BucketSide.AROUND
            }
    }
}

internal fun BucketSide.around(
    time: Long,
    size: Long,
): LongRange =
    when (this) {
        BucketSide.BELOW -> time - size..time
        BucketSide.AROUND -> time - size / 2..time + size / 2
        BucketSide.ABOVE -> time..time + size
    }

internal fun Field.numbers(): List<Double?> = (column as Column.Numbers).values

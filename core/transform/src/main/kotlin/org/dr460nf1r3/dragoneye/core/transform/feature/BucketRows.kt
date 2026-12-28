package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.standard.joinFrames
import org.dr460nf1r3.dragoneye.core.transform.standard.leadingNumber

private const val INFINITE = "inf"

/**
 * One frame with the time first and then a number field for each bucket. The data source can have a frame for each
 * bucket. If all names are numbers, the lowest one comes first. Null without a time or without a number.
 * Ported from public/app/plugins/panel/heatmap/fields.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun bucketRowsOf(frames: List<Frame>): Frame? {
    val named =
        frames.map { frame ->
            frame.copy(fields = frame.fields.map { it.copy(displayName = sourceName(it, frame, frames)) })
        }
    val joined = joinFrames(named)?.fields.orEmpty()
    val time = joined.firstOrNull { it.column is Column.Times }
    val buckets = joined.filter { it.column is Column.Numbers }
    val limits = buckets.map(::limitOf)
    val sorted = if (null in limits) buckets else buckets.sortedBy(::limitOf)
    return if (time == null || buckets.isEmpty()) null else frames.first().copy(fields = listOf(time) + sorted)
}

// A legend can have a text after the limit.
private fun limitOf(bucket: Field): Double? {
    val name = bucket.displayName.orEmpty()
    return if (name.removePrefix("+").startsWith(INFINITE, ignoreCase = true)) {
        Double.POSITIVE_INFINITY
    } else {
        leadingNumber(name)
    }
}

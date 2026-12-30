package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import java.time.Instant

/** What a surface shows one after the other. The [last] content has no end. */
internal data class Timeline<T>(
    val limited: List<Part<T>>,
    val last: T,
) {
    data class Part<T>(
        val from: Instant,
        val until: Instant,
        val content: T,
    )
}

/** What [show] makes of each overview, until the next one takes its place. */
internal fun <T> Glance.timeline(show: (WatchOverview) -> T): Timeline<T> {
    val overviews = listOf(now) + later.map { it.overview }
    val starts = listOf(Instant.EPOCH) + later.map { it.from }
    val limited =
        later.mapIndexed { index, next ->
            Timeline.Part(from = starts[index], until = next.from, content = show(overviews[index]))
        }
    return Timeline(limited, last = show(overviews.last()))
}

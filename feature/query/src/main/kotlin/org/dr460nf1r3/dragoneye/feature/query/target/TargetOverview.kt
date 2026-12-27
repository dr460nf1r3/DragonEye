package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.dr460nf1r3.dragoneye.core.query.target.TargetPool
import org.dr460nf1r3.dragoneye.core.query.target.accepts
import org.dr460nf1r3.dragoneye.core.query.target.byPool
import org.dr460nf1r3.dragoneye.core.query.target.count
import org.dr460nf1r3.dragoneye.feature.query.target.listing.uniqueIds

/** The targets that pass the [filter]. The numbers and the names of the pools are those of all targets. */
@Immutable
internal data class TargetOverview(
    val filter: TargetFilter,
    val counts: Map<ScrapeTarget.Health, Int>,
    val poolNames: List<String>,
    val pools: List<Pool>,
) {
    data class Pool(
        val name: String,
        val up: Int,
        val total: Int,
        val items: List<Item>,
    )

    data class Item(
        val id: String,
        val target: ScrapeTarget,
    )
}

internal fun List<ScrapeTarget>.overview(filter: TargetFilter): TargetOverview =
    TargetOverview(
        filter = filter,
        counts = groupingBy { it.health }.eachCount(),
        poolNames = (map { it.pool } + filter.pools).distinct().sorted(),
        pools = byPool().map { it.accepted(filter) }.filter { it.items.isNotEmpty() },
    )

private fun TargetPool.accepted(filter: TargetFilter): TargetOverview.Pool {
    val ids = targets.uniqueIds { "$name/${it.url}" }
    return TargetOverview.Pool(
        name = name,
        up = count(ScrapeTarget.Health.UP),
        total = targets.size,
        items = ids.zip(targets, TargetOverview::Item).filter { filter.accepts(it.target) },
    )
}

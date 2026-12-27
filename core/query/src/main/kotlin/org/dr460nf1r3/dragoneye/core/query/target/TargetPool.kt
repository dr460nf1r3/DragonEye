package org.dr460nf1r3.dragoneye.core.query.target

import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health

/** The targets of one scrape configuration. */
public data class TargetPool(
    val name: String,
    val targets: List<ScrapeTarget>,
)

public fun TargetPool.count(health: Health): Int = targets.count { it.health == health }

/** The pools with a target that is down come first, and also such a target in its pool. */
public fun List<ScrapeTarget>.byPool(): List<TargetPool> =
    sortedWith(compareBy({ it.health != Health.DOWN }, ScrapeTarget::url))
        .groupBy(ScrapeTarget::pool)
        .map { (name, targets) -> TargetPool(name, targets) }
        .sortedWith(compareBy({ it.count(Health.DOWN) == 0 }, TargetPool::name))

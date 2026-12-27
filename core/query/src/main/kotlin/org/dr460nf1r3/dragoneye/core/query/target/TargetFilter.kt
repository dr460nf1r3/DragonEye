package org.dr460nf1r3.dragoneye.core.query.target

/** Accepts a target that passes each part. An empty part accepts all targets. */
public data class TargetFilter(
    val health: Set<ScrapeTarget.Health> = emptySet(),
    val pools: Set<String> = emptySet(),
    /** A part of the address, of a label or of the error. */
    val search: String = "",
)

public fun TargetFilter.accepts(target: ScrapeTarget): Boolean =
    (health.isEmpty() || target.health in health) &&
        (pools.isEmpty() || target.pool in pools) &&
        texts(target).any { it.contains(search.trim(), ignoreCase = true) }

private fun texts(target: ScrapeTarget): List<String> =
    listOfNotNull(target.pool, target.url, target.lastError) + target.labels.map { (name, value) -> "$name=$value" }

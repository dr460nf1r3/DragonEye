package org.dr460nf1r3.dragoneye.feature.query.target

import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetOverviewTest {
    private val targets =
        listOf(
            target(pool = "grafana", host = "grafana:3000"),
            target(pool = "node", host = "web-1:9100"),
            target(pool = "node", host = "web-2:9100", error = "connection refused"),
            newTarget(pool = "node", host = "web-3:9100"),
        )

    @Test
    fun `the numbers count all targets, also those that the filter hides`() {
        val overview = targets.overview(TargetFilter(health = setOf(Health.DOWN)))

        val pool = overview.pools.single()
        assertEquals("node", pool.name)
        assertEquals(1 to 3, pool.up to pool.total)
        assertEquals(listOf(targets[2]), pool.items.map { it.target })
        assertEquals(mapOf(Health.UP to 2, Health.DOWN to 1, Health.UNKNOWN to 1), overview.counts)
        assertEquals(listOf("grafana", "node"), overview.poolNames)
    }

    @Test
    fun `a chosen pool that Prometheus does not know any longer can still be removed`() {
        val overview = targets.overview(TargetFilter(pools = setOf("backup")))

        assertEquals(emptyList<TargetOverview.Pool>(), overview.pools)
        assertEquals(listOf("backup", "grafana", "node"), overview.poolNames)
    }

    @Test
    fun `two targets with the same address in a pool have different ids`() {
        val twin = targets[1].copy(labels = mapOf("module" to "other"))
        val items = (targets + twin).overview(TargetFilter()).pools.flatMap { it.items }

        assertEquals(5, items.map { it.id }.toSet().size)
    }

    @Test
    fun `a target keeps its id when another one goes`() {
        val before = targets.overview(TargetFilter()).pools.flatMap { it.items }
        val after =
            targets
                .drop(2)
                .overview(TargetFilter())
                .pools
                .flatMap { it.items }

        assertEquals(2, after.size)
        assertEquals(emptyList<TargetOverview.Item>(), after - before.toSet())
    }
}

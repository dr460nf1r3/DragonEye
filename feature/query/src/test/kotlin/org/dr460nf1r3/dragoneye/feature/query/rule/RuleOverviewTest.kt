package org.dr460nf1r3.dragoneye.feature.query.rule

import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleOverviewTest {
    private val warning = alerting("DiskFull", severity = "warning")
    private val critical = alerting("DiskFull", state = Rule.State.FIRING)
    private val groups =
        listOf(
            ruleGroup(
                name = "node",
                file = "/etc/prometheus/web.yml",
                rules = listOf(warning, critical, recording("instance:cpu:rate5m")),
            ),
            ruleGroup(name = "node", file = "/etc/prometheus/db.yml", rules = listOf(critical)),
        )

    @Test
    fun `groups with the same name in two files stay apart`() {
        val overview = groups.overview(RuleFilter())

        assertEquals(
            listOf("/etc/prometheus/web.yml", "/etc/prometheus/db.yml"),
            overview.groups.map { it.source.file },
        )
        assertEquals(4, overview.rules.size)
        assertEquals(overview.rules.values.toList(), overview.groups.flatMap { it.items })
    }

    @Test
    fun `a filter does not change the id of a rule that has the name of another one`() {
        val all = groups.overview(RuleFilter())
        val firing = groups.overview(RuleFilter(states = setOf(Rule.State.FIRING)))

        assertEquals(listOf(critical, critical), firing.groups.flatMap { group -> group.items.map { it.rule } })
        assertEquals(emptyList<RuleOverview.Item>(), firing.groups.flatMap { it.items } - all.rules.values.toSet())
        assertEquals(all.counts, firing.counts)
    }

    @Test
    fun `a rule that the filter hides can still be found`() {
        val overview = groups.overview(RuleFilter(search = "no such rule"))

        assertEquals(emptyList<RuleOverview.Group>(), overview.groups)
        assertEquals(4, overview.rules.size)
    }
}

package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutPlanTest {
    private val nodes = DashboardShortcut(HOME.id, uid = "nodes", title = "Nodes")
    private val office = DashboardShortcut(OFFICE.id, uid = "mail", title = "Mail")
    private val facts =
        ShortcutFacts(
            profiles = setOf(HOME.id, OFFICE.id),
            active = HOME.id,
            isAppLocked = false,
            dashboards = mapOf(HOME.id to listOf(summary("Nodes"))),
        )

    @Test
    fun `has the first four starred dashboards of the active profile`() {
        val starred = listOf("f", "B", "a", "d", "C").map { summary(it) }
        val dashboards = starred + summary("0", isStarred = false)

        val plan = planOf(facts.copy(dashboards = mapOf(HOME.id to dashboards, OFFICE.id to dashboards)))

        assertEquals(listOf("a", "B", "C", "d"), plan.dynamic.map { it.title })
        assertEquals(setOf(HOME.id), plan.dynamic.map { it.profile }.toSet())
    }

    @Test
    fun `keeps the shortcuts of the active profile until its list is known`() {
        val plan = planOf(facts.copy(dashboards = emptyMap()), dynamic = listOf(nodes, office))

        assertEquals(listOf(nodes), plan.dynamic)
    }

    @Test
    fun `the last star that goes takes its shortcut with it`() {
        val none = mapOf(HOME.id to listOf(summary("Nodes", isStarred = false)))

        assertEquals(emptyList<Any>(), planOf(facts.copy(dashboards = none), dynamic = listOf(nodes)).dynamic)
    }

    @Test
    fun `the app lock removes the titles`() {
        val plan = planOf(facts.copy(isAppLocked = true), dynamic = listOf(nodes), pinned = listOf(nodes))

        assertEquals(emptyList<Any>(), plan.dynamic)
        assertEquals(listOf(nodes.copy(title = null)), plan.pinned)
    }

    @Test
    fun `a pinned shortcut gets its title back when the app knows it`() {
        val hidden = listOf(nodes.copy(title = null), office.copy(title = null))

        assertEquals(listOf(nodes, office.copy(title = null)), planOf(facts, pinned = hidden).pinned)
    }

    @Test
    fun `a deleted profile takes its shortcuts with it`() {
        val plan = planOf(facts.copy(profiles = setOf(HOME.id)), pinned = listOf(nodes, office))

        assertEquals(listOf(nodes), plan.pinned)
        assertEquals(listOf(office), plan.disabled)
    }

    @Test
    fun `without a profile there is no shortcut`() {
        val plan = planOf(facts.copy(profiles = emptySet(), active = null), dynamic = listOf(nodes))

        assertEquals(emptyList<Any>(), plan.dynamic)
    }

    @Test
    fun `the ID has the dashboard`() {
        val slash = DashboardShortcut(HOME.id, uid = "a/b", title = "Title")

        assertEquals("dashboard/home/nodes", nodes.id)
        assertEquals(slash, DashboardShortcut.parse(slash.id, title = "Title"))
        assertEquals(null, DashboardShortcut.parse("silence", title = "New silence"))
    }

    private fun planOf(
        facts: ShortcutFacts,
        dynamic: List<DashboardShortcut> = emptyList(),
        pinned: List<DashboardShortcut> = emptyList(),
    ) = ShortcutPlan.from(facts, PublishedShortcuts(dynamic, pinned))
}

internal fun summary(
    title: String,
    isStarred: Boolean = true,
) = DashboardSummary(uid = title.lowercase(), title = title, folder = null, tags = emptyList(), isStarred = isStarred)

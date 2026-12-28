package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

class GrafanaDashboardCatalogStackTest {
    private val profile = TestStack.profile
    private val viewer = catalogOf(StackUser.VIEWER)

    @Test
    fun `a Viewer finds the dashboards`() =
        runTest {
            val all = viewer.search(profile, "").value().associateBy { it.uid }
            val found = viewer.search(profile, "OVERVIEW").value()

            val known =
                listOf(
                    "node",
                    "panels",
                    "v2",
                    "expressions",
                    "logs",
                    "browser",
                    "annotations",
                    "variables",
                    "filters",
                    "loki-variables",
                    "repeats",
                    "sections",
                    "shared",
                ) + FAMILIES
            assertEquals(known.mapTo(mutableSetOf()) { "dragoneye-$it" }, all.keys)
            assertEquals(listOf("dragoneye-node"), found.map { it.uid })
            assertEquals("DragonEye", found.single().folder)
        }

    @Test
    fun `a Viewer loads each dashboard`() =
        runTest {
            val node = viewer.load(profile, "dragoneye-node").value()
            val panels = viewer.load(profile, "dragoneye-panels").value()
            val converted = viewer.load(profile, "dragoneye-v2").value()

            assertEquals(emptyList<String>(), node.unsupported())
            assertEquals(listOf("dragoneye-invented-panel"), panels.unsupported())
            assertEquals(listOf("Graphs", "Values", "Faults", "Collapsed"), panels.rows.map { it.title })
            assertEquals(listOf("Targets up"), converted.panels().map { it.title })
            FAMILIES.forEach { family ->
                val dashboard = viewer.load(profile, "dragoneye-$family").value()
                assertEquals(family, emptyList<String>(), dashboard.unsupported())
            }
        }

    /** The star belongs to the user and not to the dashboard, so also a user that cannot edit has it. */
    @Test
    fun `each role sets its own star`() =
        runTest {
            val catalogs = StackUser.entries.associateWith(::catalogOf)
            catalogs.values.forEach { it.setStarred(profile, STARRED, isStarred = false).value() }

            StackUser.entries.forEach { user ->
                val catalog = catalogs.getValue(user)
                catalog.setStarred(profile, STARRED, isStarred = true).value()
                assertEquals(setOf(user), catalogs.filterValues { it.hasStar() }.keys)
                catalog.setStarred(profile, STARRED, isStarred = false).value()
                assertEquals(emptySet<StackUser>(), catalogs.filterValues { it.hasStar() }.keys)
            }
        }

    @Test
    fun `each role reads the data sources`() =
        runTest {
            StackUser.entries.forEach { user ->
                assertEquals(user.name, SOURCES, catalogOf(user).dataSources(profile).value().toSet())
            }
        }

    /** A role of Grafana Enterprise can have the right to query a data source without the right to list it. */
    @Test
    fun `a Viewer who cannot list the data sources still has their scrape interval`() =
        runTest {
            val stack = StackHttp(StackUser.VIEWER)
            val withoutList =
                object : AuthenticatedHttp {
                    override suspend fun send(
                        profile: Profile,
                        request: ApiRequest,
                    ) = if (request.path == "/api/datasources") {
                        Outcome.Failure(StackError.Forbidden("datasources:read"))
                    } else {
                        stack.send(profile, request)
                    }
                }
            val catalog = GrafanaDashboardCatalog(withoutList, ParserThreads())

            assertEquals(INTERVALS, viewer.load(profile, "dragoneye-node").value().scrapeIntervals)
            assertEquals(INTERVALS, catalog.load(profile, "dragoneye-node").value().scrapeIntervals)
            assertEquals(SOURCES, catalog.dataSources(profile).value().toSet())
        }

    @Test
    fun `an unknown dashboard is not found`() =
        runTest {
            assertEquals(Outcome.Failure(StackError.NotFound), viewer.load(profile, "unknown"))
        }

    // A Viewer can read a new dashboard only after Grafana has renewed the cached permissions.
    @Test
    fun `Grafana converts an old dashboard`() =
        runTest {
            val admin = StackHttp(StackUser.DRAGON)
            val panel = """{"id": 1, "type": "text", "title": "Hello", "span": 6}"""
            val old = """{"uid": "$OLD", "title": "Old", "schemaVersion": 14, "rows": [{"panels": [$panel]}]}"""
            val body = RequestContent.Json("""{"overwrite": true, "dashboard": $old}""")
            admin.send(profile, ApiRequest(Method.POST, "/api/dashboards/db", body = body)).value()

            val loaded = catalogOf(StackUser.DRAGON).load(profile, OLD)
            admin.send(profile, ApiRequest(Method.DELETE, "/api/dashboards/uid/$OLD")).value()

            val dashboard = loaded.value()
            assertEquals(OLD to listOf("Hello"), dashboard.uid to dashboard.panels().map { it.title })
        }

    private fun catalogOf(user: StackUser) = GrafanaDashboardCatalog(StackHttp(user), ParserThreads())

    // The list and the dashboard must agree, because they get the star from different answers.
    private suspend fun GrafanaDashboardCatalog.hasStar(): Boolean {
        val isListed = search(profile, "").value().single { it.uid == STARRED }.isStarred
        assertEquals(isListed, load(profile, STARRED).value().isStarred)
        return isListed
    }

    private fun Dashboard.panels() = rows.flatMap { it.panels }

    private fun Dashboard.unsupported() = panels().mapNotNull { (it.content as? PanelContent.Unsupported)?.typeName }

    private companion object {
        val SOURCES =
            setOf(
                DataSource(
                    uid = "prometheus",
                    name = "Prometheus",
                    type = "prometheus",
                    isDefault = true,
                    scrapeInterval = "5s",
                ),
                DataSource(
                    uid = "prometheus-b",
                    name = "Prometheus B",
                    type = "prometheus",
                    isDefault = false,
                    scrapeInterval = "5s",
                ),
                DataSource(uid = "alertmanager", name = "Alertmanager", type = "alertmanager", isDefault = false),
                DataSource(uid = "loki", name = "Loki", type = "loki", isDefault = false),
                DataSource(
                    uid = "testdata",
                    name = "TestData",
                    type = "grafana-testdata-datasource",
                    isDefault = false,
                ),
            )
        val INTERVALS = mapOf("prometheus" to "5s", "prometheus-b" to "5s")
        val FAMILIES = listOf("data", "distributions", "categories", "xy", "lists", "diagrams", "profiles")
        const val OLD = "dragoneye-old"
        const val STARRED = "dragoneye-panels"
    }
}

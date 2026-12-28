package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrafanaDashboardCatalogTest {
    private val answers =
        mutableMapOf<String, Outcome<ApiResponse>>(
            "/api/search" to answer(recorded("search")),
            "/api/datasources" to answer(recorded("data-sources")),
            "/api/user/stars" to answer("""["dragoneye-node"]"""),
            "/api/dashboards/uid/dragoneye-node" to answer(recorded("dashboard-node")),
            "/api/dashboards/uid/dragoneye-panels" to answer(recorded("dashboard-panels")),
            "/api/dashboards/uid/legacy" to answer(recorded("dashboard-legacy")),
            "/api/frontend/settings" to answer("""{"namespace": "org-2", "appUrl": "https://grafana.example.org"}"""),
            CONVERTED to answer(recorded("dashboard-legacy-converted")),
        )
    private val http = FakeAuthenticatedHttp { answers[it.path] ?: Outcome.Failure(StackError.NotFound) }
    private val catalog = GrafanaDashboardCatalog(http, ParserThreads())

    @Test
    fun `lets Grafana convert an old dashboard`() =
        runTest {
            answers["/api/datasources"] = answer("[]")

            val dashboard = catalog.load(SAMPLE_PROFILE, "legacy").value()

            val targets = dashboard.rows.flatMap { row -> row.panels.flatMap { it.targets } }
            assertEquals(
                "legacy" to setOf("prometheus", "__expr__"),
                dashboard.uid to targets.map { it.sourceUid }.toSet(),
            )
            http.requests.clear()
            catalog.load(SAMPLE_PROFILE, "dragoneye-node").value()
            assertFalse("A new dashboard needs no conversion", http.requests.any { "/apis/" in it.path })
        }

    @Test
    fun `reads an old dashboard as it is when Grafana has no conversion`() =
        runTest {
            answers["/api/frontend/settings"] = answer("{}")
            assertEquals("Legacy references", catalog.load(SAMPLE_PROFILE, "legacy").value().title)

            answers["/api/frontend/settings"] = Outcome.Failure(StackError.Unreachable)
            assertEquals(StackError.Unreachable, loadError("legacy"))
        }

    @Test
    fun `searches the dashboards by their title`() =
        runTest {
            val found = catalog.search(SAMPLE_PROFILE, "node & co").value()

            val expected =
                DashboardSummary(
                    uid = "dragoneye-node",
                    title = "Node overview",
                    folder = "DragonEye",
                    tags = listOf("dragoneye", "test"),
                    isStarred = false,
                    folderUid = "ag8h20qbtkbggd",
                )
            assertEquals(expected, found.first())
            assertTrue("query" to "node & co" in http.requests.single().query)
        }

    @Test
    fun `asks for all dashboards without a text`() =
        runTest {
            assertEquals(3, catalog.search(SAMPLE_PROFILE, " ").value().size)

            val names = http.requests.single().query
            assertFalse(names.any { (name, _) -> name == "query" })
            assertTrue("Grafana gives only 1000 dashboards without a limit", "limit" to "5000" in names)
        }

    /** The answer for one dashboard does not say it, unlike the answer of the search. */
    @Test
    fun `a loaded dashboard knows if the user starred it`() =
        runTest {
            assertTrue(catalog.load(SAMPLE_PROFILE, "dragoneye-node").value().isStarred)
            assertFalse(catalog.load(SAMPLE_PROFILE, "dragoneye-panels").value().isStarred)
        }

    @Test
    fun `loads a dashboard when the user cannot read the data sources`() =
        runTest {
            answers["/api/datasources"] = Outcome.Failure(StackError.Forbidden("datasources:read"))
            answers -= CONVERTED

            val dashboard = catalog.load(SAMPLE_PROFILE, "legacy").value()

            val targets =
                dashboard.rows
                    .single()
                    .panels
                    .flatMap { it.targets }
            assertEquals(setOf("", "Prometheus", "__expr__"), targets.map { it.sourceUid }.toSet())
        }

    /** The newer API, which converts the old dashboard, does not tell what the user can do. */
    @Test
    fun `a loaded dashboard knows what the user can do with its annotations`() =
        runTest {
            val all = AnnotationRights(isAddingAllowed = true, isEditingAllowed = true, isDeletingAllowed = true)

            assertEquals(all, catalog.load(SAMPLE_PROFILE, "legacy").value().annotationRights)
            assertEquals(AnnotationRights(), catalog.load(SAMPLE_PROFILE, "dragoneye-node").value().annotationRights)
        }

    @Test
    fun `gives the error of each call that a dashboard needs`() =
        runTest {
            assertEquals(StackError.NotFound, loadError("unknown"))
            answers["/api/datasources"] = Outcome.Failure(StackError.Unreachable)
            assertEquals(StackError.Unreachable, loadError("dragoneye-node"))
            answers["/api/user/stars"] = Outcome.Failure(StackError.SignedOut)
            assertEquals(StackError.SignedOut, loadError("dragoneye-node"))
        }

    @Test
    fun `sets and removes a star`() =
        runTest {
            answers["/api/user/stars/dashboard/uid/a%2Fb%20c"] = answer("""{"message": "Dashboard starred!"}""")

            catalog.setStarred(SAMPLE_PROFILE, "a/b c", isStarred = true).value()
            catalog.setStarred(SAMPLE_PROFILE, "a/b c", isStarred = false).value()

            val path = "/api/user/stars/dashboard/uid/a%2Fb%20c"
            assertEquals(listOf(ApiRequest(Method.POST, path), ApiRequest(Method.DELETE, path)), http.requests)
        }

    @Test
    fun `lists the data sources`() =
        runTest {
            val expected =
                listOf(
                    source(uid = "alertmanager", name = "Alertmanager", type = "alertmanager"),
                    source(uid = "prometheus", name = "Prometheus", type = "prometheus", isDefault = true),
                )

            assertEquals(expected, catalog.dataSources(SAMPLE_PROFILE).value())
        }

    /** The settings also have the data sources that are a part of Grafana, and some of them have no UID. */
    @Test
    fun `uses the settings when the user cannot list the data sources`() =
        runTest {
            answers["/api/datasources"] = Outcome.Failure(StackError.Forbidden("datasources:read"))
            answers["/api/frontend/settings"] =
                answer(
                    """
                    {"datasources": {
                      "Metrics": {"uid": "prom", "name": "Metrics", "type": "prometheus", "isDefault": true,
                        "jsonData": {"timeInterval": "1m"}},
                      "-- Mixed --": {"name": "-- Mixed --", "type": "datasource", "jsonData": {}},
                      "-- Grafana --": {"uid": "grafana", "name": "-- Grafana --", "type": "datasource"}}}
                    """.trimIndent(),
                )

            val sources = catalog.dataSources(SAMPLE_PROFILE).value()
            val dashboard = catalog.load(SAMPLE_PROFILE, "dragoneye-node").value()

            val expected = source(uid = "prom", name = "Metrics", type = "prometheus", isDefault = true)
            assertEquals(listOf(expected.copy(scrapeInterval = "1m")), sources)
            assertEquals(mapOf("prom" to "1m"), dashboard.scrapeIntervals)
        }

    @Test
    fun `reads the scrape interval of the data sources`() =
        runTest {
            answers["/api/datasources"] =
                answer(
                    """
                    [{"uid": "slow", "name": "Slow", "type": "prometheus", "jsonData": {"timeInterval": "1m"}},
                     {"uid": "empty", "name": "Empty", "type": "prometheus", "jsonData": {"timeInterval": ""}},
                     {"uid": "odd", "name": "Odd", "type": "prometheus", "jsonData": null}]
                    """.trimIndent(),
                )

            val sources = catalog.dataSources(SAMPLE_PROFILE).value()
            val dashboard = catalog.load(SAMPLE_PROFILE, "dragoneye-node").value()

            assertEquals(listOf("1m", null, null), sources.map { it.scrapeInterval })
            assertEquals(mapOf("slow" to "1m"), dashboard.scrapeIntervals)
        }

    @Test
    fun `shows log lines only when the profile has a Loki data source`() =
        runTest {
            answers["/api/datasources"] =
                answer("""[{"uid": "loki", "name": "Loki", "type": "loki", "jsonData": {"maxLines": "40"}}]""")
            answers["/api/dashboards/uid/logs"] =
                answer(
                    $$"""
                    {"dashboard": {"uid": "logs", "title": "Logs", "schemaVersion": 42,
                      "templating": {"list": [{"name": "source", "type": "datasource", "query": "loki"}]},
                      "panels": [
                        {"id": 1, "type": "logs", "targets": [{"refId": "A", "expr": "x", "datasource": {"uid": "loki"}}]},
                        {"id": 2, "type": "logs", "datasource": {"uid": "${source}"}, "targets": [{"expr": "x"}]}]}}
                    """.trimIndent(),
                )

            val shown = panelsOf(SAMPLE_PROFILE.copy(lokiUid = "loki"))
            val hidden = panelsOf(SAMPLE_PROFILE)

            assertEquals(listOf(PanelContent.Logs(), PanelContent.Logs()), shown.map { it.content })
            assertEquals(
                listOf(40, 1_000),
                shown.flatMap { panel -> panel.targets.map { it.loki?.maxLines } },
            )
            val placeholder = PanelContent.Unsupported("logs", PanelContent.Unsupported.Reason.NO_LOKI)
            assertEquals(listOf(placeholder, placeholder), hidden.map { it.content })
        }

    private suspend fun panelsOf(profile: Profile) =
        catalog
            .load(profile, "logs")
            .value()
            .rows
            .flatMap { it.panels }

    @Test
    fun `an answer that is not a result is an error`() =
        runTest {
            answers["/api/datasources"] = answer("""{"message": "Bad request"}""", status = 400)
            answers["/api/search"] = answer("<html>")

            val refused = catalog.dataSources(SAMPLE_PROFILE) as Outcome.Failure
            val page = catalog.search(SAMPLE_PROFILE, "") as Outcome.Failure

            assertEquals(StackError.Server(400, "Bad request"), refused.error)
            assertTrue("/api/search" in (page.error as StackError.Malformed).detail)
        }

    private suspend fun loadError(uid: String) = (catalog.load(SAMPLE_PROFILE, uid) as Outcome.Failure).error

    private companion object {
        const val CONVERTED = "/apis/dashboard.grafana.app/v1/namespaces/org-2/dashboards/legacy"
    }
}

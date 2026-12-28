package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val API = "/apis/dashboard.grafana.app"
private const val V1 = "$API/v1/namespaces/org-2/dashboards/a"
private const val V2 = "$API/v2/namespaces/org-2/dashboards/a"
private const val VARIABLES = "$API/v2beta1/namespaces/org-2/variables"
private const val CLASSIC = "/api/dashboards/uid/a"

class DashboardAnswersTest {
    private val answers =
        mutableMapOf<String, Outcome<ApiResponse>>(
            "/api/datasources" to answer("[]"),
            "/api/user/stars" to answer("[]"),
            "/api/frontend/settings" to answer("""{"namespace": "org-2"}"""),
            CLASSIC to answer("""{"dashboard": {"uid": "a", "title": "Classic"}}"""),
            V1 to converted(),
            V2 to answer("""{"metadata": {"name": "a"}, "spec": {"title": "Sections", "layout": {}}}"""),
        )
    private val shared = mutableListOf<ApiRequest>()
    private var sharedAnswer: (Map<String, String>) -> Outcome<ApiResponse> = { answer("""{"items": []}""") }
    private val http =
        FakeAuthenticatedHttp { request ->
            if (request.path == VARIABLES) {
                shared += request
                sharedAnswer(request.query.toMap())
            } else {
                answers[request.path] ?: Outcome.Failure(StackError.NotFound)
            }
        }
    private val catalog = GrafanaDashboardCatalog(http, ParserThreads())

    @Test
    fun `reads a dashboard in the form in which it was saved`() =
        runTest {
            assertEquals("Converted", load().title)
            assertFalse("The v2 form is only for a dashboard that has it", http.requests.any { it.path == V2 })

            listOf("v2", "v2beta1").forEach { version ->
                answers[V1] = converted(version)
                val dashboard = load()
                assertEquals("Sections" to "a", dashboard.title to dashboard.uid)
                assertEquals(emptySet<DashboardNotice>(), dashboard.notices)
            }
        }

    @Test
    fun `reads the classic form when the newer API refuses the request`() =
        runTest {
            val refusals =
                listOf(StackError.NotFound, StackError.Forbidden("no"), StackError.Server(500, message = null))
            refusals.forEach { error ->
                answers[V1] = Outcome.Failure(error)
                assertEquals("Classic", load().title)
            }
            answers[V1] = answer("""{"spec": {"title": "Broken"}, "status": {"conversion": {"failed": true}}}""")
            assertEquals("Classic", load().title)
            answers["/api/frontend/settings"] = Outcome.Failure(StackError.Forbidden(null))
            assertEquals("Classic", load().title)
        }

    @Test
    fun `gives an error of the connection and does not ask again`() =
        runTest {
            answers[V1] = Outcome.Failure(StackError.SignedOut)
            assertEquals(Outcome.Failure(StackError.SignedOut), catalog.load(SAMPLE_PROFILE, "a"))
            assertEquals(1, http.requests.count { it.path == CLASSIC })

            answers[V1] = converted("v2")
            answers[V2] = Outcome.Failure(StackError.Unreachable)
            assertEquals(Outcome.Failure(StackError.Unreachable), catalog.load(SAMPLE_PROFILE, "a"))
        }

    @Test
    fun `says that the sections are missing when the server does not give them`() =
        runTest {
            answers[V1] = converted("v2")
            answers[V2] = Outcome.Failure(StackError.Server(406, message = null))

            val dashboard = load()

            assertEquals("Converted", dashboard.title)
            assertEquals(setOf(DashboardNotice.SIMPLIFIED_SECTIONS), dashboard.notices)
        }

    @Test
    fun `asks for the shared variables only when the dashboard uses them`() =
        runTest {
            load()
            assertTrue(shared.isEmpty())

            answers[V1] = converted(choice = """{"global": "all", "folder": ["zone"]}""", folder = "ops")
            sharedAnswer = { query ->
                val isGlobal = query.getValue("labelSelector").startsWith("!")
                answer(items(if (isGlobal) listOf("job", "own") else listOf("zone", "other")))
            }
            val dashboard = load()

            assertEquals(listOf("job", "zone", "own"), dashboard.variables.map { it.name })
            val selectors = shared.map { it.query.toMap().getValue("labelSelector") }
            assertEquals(setOf("!grafana.app/folder", "grafana.app/folder=ops"), selectors.toSet())
        }

    @Test
    fun `reads all parts of the list`() =
        runTest {
            answers[V1] = converted(choice = """{"global": "all"}""")
            sharedAnswer = { query ->
                val next = if ("continue" in query) "" else """, "metadata": {"continue": "2"}"""
                answer(items(listOf(if ("continue" in query) "second" else "first"), next))
            }

            assertEquals(listOf("first", "second", "own"), load().variables.map { it.name })
            assertEquals("A dashboard without a folder needs one list", 2, shared.size)
        }

    @Test
    fun `opens the dashboard without the shared variables when they are not readable`() =
        runTest {
            answers[V1] = converted(choice = """{"global": "all"}""")
            sharedAnswer = { Outcome.Failure(StackError.Forbidden(null)) }

            val dashboard = load()

            assertEquals(listOf("own"), dashboard.variables.map { it.name })
            assertEquals(setOf(DashboardNotice.MISSING_SHARED_VARIABLES), dashboard.notices)
        }

    @Test
    fun `knows when a text or a shared variable has the name of the user`() =
        runTest {
            assertFalse(load().hasAccountNames)
            answers[V1] = converted(text = "\${__user.login} \$__org")
            assertTrue(load().hasAccountNames)
            answers[V1] = converted(text = "\$__username", choice = """{"global": "all"}""")
            assertFalse(load().hasAccountNames)
            sharedAnswer = { answer(items(listOf("job"), query = "\$__namespace")) }
            assertTrue(load().hasAccountNames)
        }

    private suspend fun load(): Dashboard = catalog.load(SAMPLE_PROFILE, "a").value()

    private fun converted(
        version: String = "v0alpha1",
        choice: String? = null,
        folder: String? = null,
        text: String = "",
    ): Outcome<ApiResponse> {
        val annotations =
            listOfNotNull(
                choice?.let { """"grafana.app/useCrossDashboardVariables": ${JsonPrimitive(it)}""" },
                folder?.let { """"grafana.app/folder": "$it"""" },
            ).joinToString()
        val own = """{"type": "custom", "name": "own", "query": "$text"}"""
        return answer(
            """
            {"metadata": {"name": "a", "annotations": {$annotations}},
             "spec": {"title": "Converted", "templating": {"list": [$own]}},
             "status": {"conversion": {"failed": false, "storedVersion": "$version"}}}
            """.trimIndent(),
        )
    }

    private fun items(
        names: List<String>,
        options: String = "",
        query: String = "x",
    ): String {
        val items = names.map { """{"spec": {"kind": "CustomVariable", "spec": {"name": "$it", "query": "$query"}}}""" }
        return """{"items": [${items.joinToString()}]$options}"""
    }
}

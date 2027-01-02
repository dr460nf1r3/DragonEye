package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private const val DASHBOARD = "dragoneye-annotations"
private const val SERVICE_ACCOUNTS = "/api/serviceaccounts"

/** The annotations come from `scripts/stack-accounts.sh`, which wrote them at the first start of the stack. */
class GrafanaAnnotationStackTest {
    private val profile = TestStack.profile
    private val now = Clock.systemUTC().instant().truncatedTo(ChronoUnit.MILLIS)

    @Test
    fun `Grafana permits a change to an Editor and not to a Viewer`() =
        runTest {
            val rights = StackUser.entries.associateWith { dashboard(it).annotationRights }

            val all = AnnotationRights(isAddingAllowed = true, isEditingAllowed = true, isDeletingAllowed = true)
            assertEquals(
                mapOf(StackUser.DRAGON to all, StackUser.EDITOR to all, StackUser.VIEWER to AnnotationRights()),
                rights,
            )
        }

    @Test
    fun `a Viewer reads the annotations of each query`() =
        runTest {
            val queries = dashboard(StackUser.VIEWER).annotations.associateBy { it.name }

            val own = read(StackUser.VIEWER, queries.getValue("Annotations & Alerts"))
            assertTrue(own.map { it.text }.containsAll(listOf("Restarted Prometheus", "Changed the scrape interval")))
            assertEquals(1L, own.single { it.text == "Changed the scrape interval" }.panelId)
            val maintenance = own.single { "maintenance" in it.tags }
            assertEquals(Duration.ofMinutes(3), Duration.between(maintenance.start, maintenance.end))

            val releases = read(StackUser.VIEWER, queries.getValue("Releases")).map { it.text to it.panelId }
            assertEquals(listOf("Release 1.2 of the relay" to null), releases)

            assertEquals(Source.Unsupported, queries.getValue("Log lines").source)
        }

    @Test
    fun `the target that is always down is one annotation without an end in the past`() =
        runTest {
            val query = dashboard(StackUser.VIEWER).annotations.single { it.source is Source.Prometheus }

            val down = read(StackUser.VIEWER, query, Duration.ofMinutes(1)).single()

            assertEquals("missing is down" to listOf("missing"), down.title to down.tags)
            val end = checkNotNull(down.end) { "The annotation is a point" }
            assertTrue("$end is not the present", end >= now - Duration.ofSeconds(30))
        }

    @Test
    fun `an Editor creates, changes and deletes an annotation`() =
        runTest {
            val editor = GrafanaAnnotationEditor(StackHttp(StackUser.EDITOR), ParserThreads())
            val draft =
                AnnotationDraft(
                    text = "Test of the app",
                    tags = listOf("app"),
                    start = now - Duration.ofMinutes(2),
                    end = now,
                )

            val id =
                editor.create(profile = profile, target = AnnotationTarget.OfPanel(DASHBOARD, 2), draft = draft).value()
            try {
                val created = ownAnnotation(id)
                assertEquals(
                    draft,
                    created?.run { AnnotationDraft(text = text, tags = tags, start = start, end = end) },
                )
                assertEquals(Triple(DASHBOARD, 2L, "editor"), created?.run { Triple(dashboardUid, panelId, author) })
                assertTrue("app" in editor.tags(profile).value())

                val point = draft.copy(text = "Changed", end = null)
                editor.update(profile = profile, id = id, before = draft, after = point).value()
                assertEquals(listOf("Changed", listOf("app"), null), ownAnnotation(id)?.run { listOf(text, tags, end) })

                val formOfAnother = draft
                val withoutTags = formOfAnother.copy(tags = emptyList())
                editor.update(profile = profile, id = id, before = formOfAnother, after = withoutTags).value()
                val changed = ownAnnotation(id)
                assertEquals(listOf("Changed", emptyList<String>(), null), changed?.run { listOf(text, tags, end) })
            } finally {
                withContext(NonCancellable) { editor.delete(profile, id).value() }
            }
            assertNull(ownAnnotation(id))
        }

    @Test
    fun `an Editor creates an annotation without a panel and one without a dashboard`() =
        runTest {
            val editor = GrafanaAnnotationEditor(StackHttp(StackUser.EDITOR), ParserThreads())
            val draft = AnnotationDraft(text = "Cause", tags = listOf("root-cause"), start = now, end = null)
            val places =
                mapOf(AnnotationTarget.OfDashboard(DASHBOARD) to DASHBOARD, AnnotationTarget.Organisation to null)

            places.forEach { (target, dashboard) ->
                val id = editor.create(profile = profile, target = target, draft = draft).value()
                try {
                    val request =
                        AnnotationListRequest(
                            limit = 10,
                            tags = draft.tags,
                            dashboardUid = null,
                            range = null,
                        )
                    val created = sourceOf(StackUser.VIEWER).list(profile, request).value().single { it.id == id }
                    assertEquals(dashboard to null, created.dashboardUid to created.panelId)
                } finally {
                    withContext(NonCancellable) { editor.delete(profile, id).value() }
                }
            }
        }

    @Test
    fun `Grafana refuses the annotation of a Viewer`() =
        runTest {
            val viewer = GrafanaAnnotationEditor(StackHttp(StackUser.VIEWER), ParserThreads())
            val draft = AnnotationDraft(text = "No", tags = emptyList(), start = now, end = null)

            listOf(AnnotationTarget.OfPanel(DASHBOARD, 1), AnnotationTarget.Organisation).forEach { target ->
                val outcome = viewer.create(profile = profile, target = target, draft = draft)
                assertTrue("$target: $outcome", (outcome as? Outcome.Failure)?.error is StackError.Forbidden)
            }
        }

    /** The app compares this name with the login of the profile, so it decides who can edit an annotation. */
    @Test
    fun `an annotation of a service account has its login`() =
        runTest {
            val admin = StackHttp(StackUser.DRAGON)
            val account =
                admin
                    .post(path = SERVICE_ACCOUNTS, body = """{"name": "annotator", "role": "Editor"}""")
                    .text("id")
                    .orEmpty()
            try {
                val key =
                    admin
                        .post(path = "$SERVICE_ACCOUNTS/$account/tokens", body = """{"name": "test"}""")
                        .text("key")
                        .orEmpty()
                val http = StackHttp { "Bearer $key" }
                val login = http.send(profile, ApiRequest(Method.GET, "/api/user")).value().body
                val editor = GrafanaAnnotationEditor(http, ParserThreads())
                val draft = AnnotationDraft(text = "By a service account", tags = emptyList(), start = now, end = null)
                val id =
                    editor
                        .create(profile = profile, target = AnnotationTarget.OfPanel(DASHBOARD, 1), draft = draft)
                        .value()
                val author = ownAnnotation(id)?.author
                editor.delete(profile, id).value()

                assertEquals(json(login).text("login"), author)
            } finally {
                withContext(NonCancellable) {
                    admin.send(profile, ApiRequest(Method.DELETE, "$SERVICE_ACCOUNTS/$account")).value()
                }
            }
        }

    private suspend fun AuthenticatedHttp.post(
        path: String,
        body: String,
    ) = json(send(profile, ApiRequest(Method.POST, path, body = RequestContent.Json(body))).value().body)

    private fun json(text: String) = tolerantJson.parseToJsonElement(text).jsonObject

    private suspend fun ownAnnotation(id: Long): ChartEvent.Annotation? {
        val query = dashboard(StackUser.VIEWER).annotations.single { it.isBuiltIn }
        return read(StackUser.VIEWER, query).find { it.id == id }
    }

    private suspend fun dashboard(user: StackUser) =
        GrafanaDashboardCatalog(StackHttp(user), ParserThreads()).load(profile, DASHBOARD).value()

    private suspend fun read(
        user: StackUser,
        query: AnnotationQuery,
        length: Duration = Duration.ofDays(7),
    ): List<ChartEvent.Annotation> {
        val request =
            AnnotationRequest(
                query = query,
                dashboardUid = DASHBOARD,
                panel =
                    PanelRequest(
                        targets = emptyList(),
                        range = TimeRange(start = now - length, end = now + Duration.ofMinutes(1)),
                        intervalMilliseconds = 15_000,
                        maxDataPoints = 500,
                        zone = ZoneOffset.UTC,
                    ),
            )
        return sourceOf(user).read(profile, request).value()
    }

    private fun sourceOf(user: StackUser): GrafanaAnnotationSource {
        val http = StackHttp(user)
        return GrafanaAnnotationSource(http, ParserThreads(), GrafanaPanelQueries(http, ParserThreads()))
    }
}

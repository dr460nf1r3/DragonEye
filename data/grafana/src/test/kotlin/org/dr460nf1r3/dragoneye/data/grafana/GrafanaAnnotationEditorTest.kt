package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant

private val PANEL = AnnotationTarget.OfPanel(dashboardUid = "node", panelId = 2)

class GrafanaAnnotationEditorTest {
    private val http = FakeAuthenticatedHttp { answer("""{"id": 12, "message": "Annotation added"}""") }
    private val editor = GrafanaAnnotationEditor(http, ParserThreads())
    private val draft =
        AnnotationDraft(
            text = "Restart",
            tags = listOf("node"),
            start = Instant.ofEpochMilli(1_000),
            end = Instant.ofEpochMilli(5_000),
        )

    @Test
    fun `creates an annotation of the panel and gives its ID`() =
        runTest {
            assertEquals(
                12L,
                editor.create(profile = SAMPLE_PROFILE, target = PANEL, draft = draft).value(),
            )

            val sent =
                """
                {"time": 1000, "timeEnd": 5000, "text": "Restart", "tags": ["node"],
                                "dashboardUID": "node", "panelId": 2}
                """.trimIndent()
            assertEquals(Triple(Method.POST, "/api/annotations", json(sent)), sent())
        }

    /** Grafana takes an annotation without a dashboard for one of the organisation. */
    @Test
    fun `sends no panel for a dashboard, and no dashboard for the organisation`() =
        runTest {
            val content = """"time": 1000, "timeEnd": 5000, "text": "Restart", "tags": ["node"]"""
            val sent =
                mapOf(
                    AnnotationTarget.OfDashboard("node") to """{$content, "dashboardUID": "node"}""",
                    AnnotationTarget.Organisation to "{$content}",
                )

            sent.forEach { (target, body) ->
                http.requests.clear()
                editor.create(profile = SAMPLE_PROFILE, target = target, draft = draft).value()
                assertEquals(Triple(Method.POST, "/api/annotations", json(body)), sent())
            }
        }

    @Test
    fun `a change sends only what differs, so the change of another person stays`() =
        runTest {
            val changes =
                listOf(
                    draft.copy(text = "Reboot") to """{"text": "Reboot"}""",
                    draft.copy(tags = emptyList()) to """{"tags": []}""",
                    draft.copy(start = Instant.ofEpochMilli(2_000)) to """{"time": 2000}""",
                    draft.copy(end = Instant.ofEpochMilli(9_000)) to """{"timeEnd": 9000}""",
                )

            changes.forEach { (after, sent) ->
                http.requests.clear()
                editor.update(profile = SAMPLE_PROFILE, id = 12, before = draft, after = after).value()
                assertEquals(Triple(Method.PATCH, "/api/annotations/12", json(sent)), sent())
            }
        }

    @Test
    fun `a point sends both of its times, because Grafana keeps the old end otherwise`() =
        runTest {
            val point = draft.copy(end = null)
            editor.update(profile = SAMPLE_PROFILE, id = 12, before = draft, after = point).value()
            assertEquals(json("""{"timeEnd": 1000}"""), sent().third)

            http.requests.clear()
            val moved = point.copy(start = Instant.ofEpochMilli(3_000))
            editor.update(profile = SAMPLE_PROFILE, id = 12, before = point, after = moved).value()
            assertEquals(json("""{"time": 3000, "timeEnd": 3000}"""), sent().third)
        }

    @Test
    fun `no change needs no request`() =
        runTest {
            assertEquals(
                Outcome.Success(Unit),
                editor.update(profile = SAMPLE_PROFILE, id = 12, before = draft, after = draft),
            )

            assertEquals(0, http.requests.size)
        }

    @Test
    fun `deletes an annotation`() =
        runTest {
            editor.delete(SAMPLE_PROFILE, 12).value()

            assertEquals(Method.DELETE to "/api/annotations/12", http.requests.single().run { method to path })
            assertFalse("It counts as a read", http.requests.single().isRead)
        }

    @Test
    fun `gives the tags without their numbers`() =
        runTest {
            http.answer =
                { answer("""{"result": {"tags": [{"tag": "node", "count": 2}, {"tag": "deploy", "count": 1}]}}""") }

            assertEquals(listOf("node", "deploy"), editor.tags(SAMPLE_PROFILE).value())
        }

    @Test
    fun `gives the reason why Grafana refuses an annotation`() =
        runTest {
            http.answer = { answer("""{"message": "timeEnd before time"}""", status = 400) }

            assertEquals(
                Outcome.Failure(StackError.Server(400, "timeEnd before time")),
                editor.create(profile = SAMPLE_PROFILE, target = PANEL, draft = draft),
            )
        }

    /** Grafana did what the user wanted, so a second attempt would make a second annotation. */
    @Test
    fun `an unreadable answer to a new annotation counts as a lost one`() =
        runTest {
            val lost = Outcome.Failure(StackError.AnswerLost)

            val outcomes =
                listOf("<html>", "", """{"message": "Annotation added"}""").map { text ->
                    http.answer = { answer(text) }
                    editor.create(profile = SAMPLE_PROFILE, target = PANEL, draft = draft)
                }

            assertEquals(listOf(lost, lost, lost), outcomes)
        }

    @Test
    fun `a change and a deletion do not need a readable answer`() =
        runTest {
            http.answer = { answer("<html>") }

            val after = draft.copy(text = "Reboot")
            assertEquals(
                Outcome.Success(Unit),
                editor.update(profile = SAMPLE_PROFILE, id = 12, before = draft, after = after),
            )
            assertEquals(Outcome.Success(Unit), editor.delete(SAMPLE_PROFILE, 12))
        }

    // A repeat of a request that is not a read could make a second annotation.
    private fun sent() =
        http.requests
            .single()
            .apply { assertFalse("It counts as a read", isRead) }
            .run { Triple(method, path, json(body.cast<RequestContent.Json>().text)) }
}

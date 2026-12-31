package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

private val RANGE = TimeRange(start = Instant.EPOCH, end = Instant.ofEpochMilli(600_000))

class GrafanaAnnotationSourceTest {
    private val http = FakeAuthenticatedHttp { answer("[]") }
    private val source =
        GrafanaAnnotationSource(http, ParserThreads(), GrafanaPanelQueries(http, ParserThreads()))

    @Test
    fun `reads a range of a panel, and a point that belongs to no panel`() =
        runTest {
            http.answer = {
                answer(
                    """
                    [{"id": 4, "dashboardUID": "node", "panelId": 2, "time": 1000, "timeEnd": 5000, "text": "Maintenance",
                      "tags": ["node"], "login": "dragon", "email": "dragon@dragoneye.test", "avatarUrl": "/avatar/1"},
                     {"id": 5, "dashboardUID": null, "time": 2000, "timeEnd": 2000, "text": "Release", "tags": null}]
                    """.trimIndent(),
                )
            }

            val range =
                ChartEvent.Annotation(
                    start = Instant.ofEpochMilli(1_000),
                    end = Instant.ofEpochMilli(5_000),
                    text = "Maintenance",
                    tags = listOf("node"),
                    color = "red",
                    id = 4,
                    dashboardUid = "node",
                    panelId = 2,
                    author = "dragon",
                )
            val point =
                ChartEvent.Annotation(
                    start = Instant.ofEpochMilli(2_000),
                    end = null,
                    text = "Release",
                    tags = emptyList(),
                    color = "red",
                    id = 5,
                )
            assertEquals(listOf(range, point), read(Source.ThisDashboard(limit = 100)))
        }

    @Test
    fun `an annotation of an alert has the color of its state`() =
        runTest {
            val states = listOf("Alerting", "Normal", "Pending", "NoData", "other")
            http.answer =
                { answer(states.joinToString(prefix = "[", postfix = "]") { state -> """{"newState": "$state"}""" }) }

            val colors = read(Source.ThisDashboard(limit = 100)).map { it.color }

            assertEquals(listOf("red", "green", "yellow", "gray", "red"), colors)
        }

    @Test
    fun `asks for the annotations of the dashboard without tags`() =
        runTest {
            read(Source.ThisDashboard(limit = 100))

            val expected = listOf("from" to "0", "to" to "600000", "limit" to "100", "dashboardUID" to "node")
            assertEquals("/api/annotations" to expected, http.requests.single().run { path to query })
        }

    @Test
    fun `asks for each tag and not for the dashboard`() =
        runTest {
            read(Source.Tagged(listOf("deploy", "node"), isAnyEnough = true, limit = 7))

            val expected =
                listOf(
                    "from" to "0",
                    "to" to "600000",
                    "limit" to "7",
                    "matchAny" to "true",
                    "tags" to "deploy",
                    "tags" to "node",
                )
            assertEquals(expected, http.requests.single().query)
        }

    /** Ported from public/app/plugins/panel/annolist/AnnoListPanel.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
    @Test
    fun `a list only asks for the limits that it has`() =
        runTest {
            val all = AnnotationListRequest(limit = 10, tags = emptyList(), dashboardUid = null, range = null)
            val few = all.copy(tags = listOf("a", "b"), dashboardUid = "node", range = RANGE)

            listOf(all, few).forEach { source.list(SAMPLE_PROFILE, it).value() }

            val common = listOf("type" to "annotation", "limit" to "10")
            val limits =
                listOf("dashboardUID" to "node", "from" to "0", "to" to "600000", "tags" to "a", "tags" to "b")
            assertEquals(listOf(common, common + limits), http.requests.map { it.query })
            assertEquals(setOf("/api/annotations"), http.requests.map { it.path }.toSet())
        }

    @Test
    fun `a list has the annotations in the order of the answer`() =
        runTest {
            http.answer = {
                answer(
                    """
                    [{"id": 5, "dashboardUID": "disk", "panelId": 2, "time": 9000, "timeEnd": 9000, "text": "B",
                      "login": "dragon"},
                     {"id": 4, "time": 1000, "text": "A"}]
                    """.trimIndent(),
                )
            }

            val request = AnnotationListRequest(limit = 10, tags = emptyList(), dashboardUid = null, range = null)
            val listed = source.list(SAMPLE_PROFILE, request).value()

            val expected = listOf(listOf("B", "disk", 2L, "dragon"), listOf("A", null, null, null))
            assertEquals(expected, listed.map { listOf(it.text, it.dashboardUid, it.panelId, it.author) })
        }

    @Test
    fun `joins the samples of a Prometheus query with the step of the data source`() =
        runTest {
            http.answer = {
                answer(
                    """
                    {"results": {"Anno": {"status": 200, "frames": [{
                      "schema": {"meta": {"type": "timeseries-multi", "executedQueryString": "Expr: up\nStep: 15s"},
                        "fields": [{"name": "Time", "type": "time"},
                          {"name": "Value", "type": "number", "labels": {"job": "node"}}]},
                      "data": {"values": [[15000, 30000, 60000], [1, 1, 1]]}}]}}}
                    """.trimIndent(),
                )
            }

            val query =
                Source
                    .Prometheus(
                        sourceUid = "prometheus",
                        expression = "up == bool 0",
                        step = "15s",
                        titleFormat = "{{job}}",
                    )
            val annotations = read(query)

            assertEquals(listOf(30_000L, null), annotations.map { it.end?.toEpochMilli() })
            assertEquals(listOf("node", "node"), annotations.map { it.title })
            val sent =
                json(
                    http.requests
                        .single()
                        .body
                        .cast<RequestContent.Json>()
                        .text,
                ).groups("queries").single()
            assertTrue("The query changes something", http.requests.single().isRead)
            assertEquals(
                listOf("Anno", "up == bool 0", "15s", "true"),
                listOf("refId", "expr", "interval", "range").map(sent::text),
            )
        }

    @Test
    fun `gives the reason of a failure`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.Forbidden("no")) }

            val outcome = source.read(SAMPLE_PROFILE, requestOf(Source.ThisDashboard(limit = 100)))

            assertEquals(Outcome.Failure(StackError.Forbidden("no")), outcome)
        }

    private suspend fun read(query: Source) = source.read(SAMPLE_PROFILE, requestOf(query)).value()

    private fun requestOf(query: Source) =
        AnnotationRequest(
            query =
                AnnotationQuery(
                    name = "Notes",
                    color = "red",
                    isOn = true,
                    isHidden = false,
                    isBuiltIn = false,
                    source = query,
                ),
            dashboardUid = "node",
            panel =
                PanelRequest(
                    targets = emptyList(),
                    range = RANGE,
                    intervalMilliseconds = 1_000,
                    maxDataPoints = 600,
                    zone = ZoneOffset.UTC,
                ),
        )
}

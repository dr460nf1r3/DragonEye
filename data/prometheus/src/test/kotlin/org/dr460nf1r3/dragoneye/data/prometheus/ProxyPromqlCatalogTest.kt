package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ProxyPromqlCatalogTest {
    private val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, recorded("label-values"))) }
    private val catalog = ProxyPromqlCatalog(http, ParserThreads())
    private val range = TimeRange(start = Instant.ofEpochSecond(60), end = Instant.ofEpochSecond(120))
    private val period = listOf("start" to "60", "end" to "120")
    private val limit = "limit" to "1000"

    /** A dot is part of the name of an OpenTelemetry metric, and Prometheus reads the text two times. */
    @Test
    fun `finds the metrics that contain a text`() =
        runTest {
            catalog.metrics(SAMPLE_PROFILE, range, "http.server").expectSuccess()
            catalog.metrics(SAMPLE_PROFILE, range, "").expectSuccess()

            val match = "match[]" to """{__name__=~".*\\Qhttp.server\\E.*"}"""
            val path = "$API/label/__name__/values"
            val expected = listOf(period + match + limit, period + limit).map { ApiRequest(Method.GET, path, it) }
            assertEquals(expected, http.requests)
        }

    @Test
    fun `asks for the labels and the values of a selector`() =
        runTest {
            val names = catalog.labelNames(SAMPLE_PROFILE, range, """up{job="a"}""").expectSuccess()
            catalog
                .labelValues(profile = SAMPLE_PROFILE, range = range, label = "http.method", selector = null)
                .expectSuccess()

            assertEquals(listOf("alertmanager", "grafana", "missing", "node", "prometheus"), names)
            val expected =
                listOf(
                    ApiRequest(Method.GET, "$API/labels", period + ("match[]" to """up{job="a"}""") + limit),
                    ApiRequest(Method.GET, "$API/label/http.method/values", period + limit),
                )
            assertEquals(expected, http.requests)
        }

    /** Two services can explain a metric in different ways. The completion only has room for one. */
    @Test
    fun `gives the first description of each metric`() =
        runTest {
            http.answer = { Outcome.Success(ApiResponse(200, recorded("metadata"))) }

            val metadata = catalog.metadata(SAMPLE_PROFILE).expectSuccess()

            assertEquals(2, metadata.size)
            assertEquals("Network device property: dormant", metadata["node_network_dormant"]?.help)
            assertEquals("gauge", metadata["go_sched_goroutines_not_in_go_goroutines"]?.type)
            val query = listOf("limit_per_metric" to "1")
            assertEquals(ApiRequest(Method.GET, "$API/metadata", query), http.requests.single())
        }

    private companion object {
        const val API = "/api/datasources/proxy/uid/prometheus/api/v1"
    }
}

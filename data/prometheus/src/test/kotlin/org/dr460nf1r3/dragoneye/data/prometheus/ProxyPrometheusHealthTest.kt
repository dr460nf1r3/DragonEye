package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics.Failures
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ProxyPrometheusHealthTest {
    // The answers by the last part of the path, or by the expression of the query.
    private val answers =
        mutableMapOf(
            "buildinfo" to recorded("buildinfo"),
            "runtimeinfo" to recorded("runtimeinfo"),
            "metrics" to recorded("metrics.txt"),
            "targets" to recorded("targets"),
            "rules" to recorded("rules"),
            "failed" to recorded("failed-notifications"),
            "reload" to recorded("alertmanager-reload"),
        )
    private val http =
        FakeAuthenticatedHttp { request ->
            answers[keyOf(request)]
                ?.let { Outcome.Success(ApiResponse(200, it)) }
                ?: Outcome.Failure(StackError.Forbidden("No access"))
        }
    private val source = ProxyPrometheusHealth(http, ParserThreads())

    @Test
    fun `reads the state of Prometheus`() =
        runTest {
            val configuration = ConfigurationReload(isSuccessful = true, Instant.parse("2026-12-27T08:13:49Z"))
            val started = Instant.parse("2026-12-27T08:13:48.457246078Z")
            val expected =
                PrometheusHealth(
                    version = Reading.Known("3.16.0"),
                    runtime =
                        Reading.Known(
                            PrometheusHealth.Runtime(
                                startedAt = started,
                                configuration = configuration,
                                retention = "15d",
                                corruptions = 0,
                            ),
                        ),
                    storage = Reading.Known(PrometheusHealth.Storage(series = 8_716, bytes = 19_769_011)),
                    targets = Reading.Known(PrometheusHealth.Share(failed = 1, total = 2)),
                    rules = Reading.Known(PrometheusHealth.Share(failed = 0, total = 2)),
                )

            assertEquals(expected, source.health(SAMPLE_PROFILE))
            val rules = http.requests.single { it.path.endsWith("/rules") }
            assertEquals(listOf("exclude_alerts" to "true"), rules.query)
        }

    @Test
    fun `counts the rules with an error`() =
        runTest {
            answers["rules"] = recorded("rules").replaceFirst(oldValue = "\"ok\"", newValue = "\"err\"")

            assertEquals(
                Reading.Known(PrometheusHealth.Share(failed = 1, total = 2)),
                source.health(SAMPLE_PROFILE).rules,
            )
        }

    /** Prometheus writes `null` for the alerts that the request does not want. */
    @Test
    fun `reads rules without their alerts`() =
        runTest {
            val rule = """{"type":"alerting","name":"a","query":"up","health":"ok","alerts":null}"""
            answers["rules"] = """{"status":"success","data":{"groups":[{"name":"g","rules":[$rule]}]}}"""

            val expected = PrometheusHealth.Share(failed = 0, total = 1)
            assertEquals(Reading.Known(expected), source.health(SAMPLE_PROFILE).rules)
        }

    @Test
    fun `a part without the right does not hide the others`() =
        runTest {
            answers -= setOf("runtimeinfo", "metrics")

            val health = source.health(SAMPLE_PROFILE)

            assertEquals(Reading.NotPermitted("No access"), health.runtime)
            assertEquals(Reading.NotPermitted("No access"), health.storage)
            assertEquals(Reading.Known("3.16.0"), health.version)
        }

    /** A server that only speaks the API of Prometheus, for example Thanos, has other metrics. */
    @Test
    fun `other metrics have no storage`() =
        runTest {
            answers["metrics"] = "up 1"

            assertEquals(Reading.NotAvailable, source.health(SAMPLE_PROFILE).storage)
        }

    @Test
    fun `an Alertmanager without failures has an empty list`() =
        runTest {
            val metrics = source.alertmanager(SAMPLE_PROFILE)

            val loaded = Instant.parse("2026-12-27T08:13:48Z")
            assertEquals(Reading.Known(ConfigurationReload(isSuccessful = true, loaded)), metrics.configuration)
            assertEquals(Reading.Known(emptyList<Failures>()), metrics.failures)
            val failures = "sum by (integration) (increase(alertmanager_notifications_failed_total[24h]))"
            val sent = http.requests.map(::expressionOf)
            assertTrue("$sent", failures in sent)
        }

    @Test
    fun `lists the integrations that failed and the worst one first`() =
        runTest {
            answers["failed"] = vector("email" to "0.4", "webhook" to "12.6", "slack" to "0", "sns" to "NaN")
            answers["reload"] = recorded("alertmanager-reload").replace(oldValue = "\"1\"", newValue = "\"0\"")

            val metrics = source.alertmanager(SAMPLE_PROFILE)

            val expected = listOf(Failures("webhook", count = 13), Failures("email", count = 1))
            assertEquals(Reading.Known(expected), metrics.failures)
            assertEquals(false, (metrics.configuration as Reading.Known).value.isSuccessful)
        }

    @Test
    fun `an Alertmanager that Prometheus does not scrape has no metrics`() =
        runTest {
            answers["failed"] = vector()
            answers["reload"] = vector()

            val metrics = source.alertmanager(SAMPLE_PROFILE)

            assertEquals(Reading.NotAvailable to Reading.NotAvailable, metrics.failures to metrics.configuration)
        }

    private fun expressionOf(request: ApiRequest): String? {
        val form = request.body as? RequestContent.Form
        return form?.run { fields.toMap()["query"] }
    }

    private fun keyOf(request: ApiRequest): String {
        val expression = expressionOf(request)
        return when {
            expression == null -> request.path.substringAfterLast('/')
            "failed" in expression -> "failed"
            else -> "reload"
        }
    }

    private fun vector(vararg values: Pair<String, String>): String {
        val samples =
            values.joinToString { (name, value) -> """{"metric":{"integration":"$name"},"value":[1,"$value"]}""" }
        return """{"status":"success","data":{"resultType":"vector","result":[$samples]}}"""
    }
}

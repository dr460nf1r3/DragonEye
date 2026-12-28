package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/** A Viewer has the fewest rights, and a variable must work for this role too. */
class ProxyLabelQueriesStackTest {
    private val queries = ProxyLabelQueries(StackHttp(StackUser.VIEWER), ParserThreads())
    private val profile = TestStack.profile
    private val source = profile.prometheusUid
    private val now = Clock.systemUTC().instant().truncatedTo(ChronoUnit.SECONDS)
    private val range = TimeRange(start = now - Duration.ofMinutes(5), end = now)
    private val past = TimeRange(start = Instant.ofEpochSecond(1_000), end = Instant.ofEpochSecond(2_000))

    @Test
    fun `gives the names of the labels of a series`() =
        runTest {
            assertEquals(
                listOf("__name__", "instance", "job"),
                names(matches = listOf("""up{job="node"}""")).value(),
            )
            assertTrue("mode" in names(matches = emptyList()).value())
        }

    @Test
    fun `gives the values of a label with and without a selector`() =
        runTest {
            val all = jobs(matches = emptyList()).value()
            val node = jobs(matches = listOf("node_uname_info")).value()

            assertTrue("The jobs are $all", all.containsAll(listOf("node", "prometheus")))
            assertEquals(listOf("node"), node)
        }

    @Test
    fun `a label has no values in a period without samples`() =
        runTest {
            assertEquals(emptyList<String>(), jobs(matches = emptyList(), range = past).value())
        }

    @Test
    fun `gives the metrics that match the whole pattern`() =
        runTest {
            assertEquals(
                listOf("node_load1", "node_load5"),
                metrics("node_load[15]").value(),
            )
        }

    @Test
    fun `gives only the metrics that have samples in the period`() =
        runTest {
            assertEquals(emptyList<String>(), metrics("node_load[15]", range = past).value())
        }

    @Test
    fun `gives the samples of a query`() =
        runTest {
            val sample = result("""up{job="node"}""").value().single()

            assertEquals("""up{instance="127.0.0.1:9100",job="node"} 1 ${now.toEpochMilli()}""", sample)
        }

    @Test
    fun `gives the message of Prometheus for a broken query`() =
        runTest {
            val error = result("sum(").error() as StackError.Server

            val message = error.message.orEmpty()
            assertTrue("The message is $message", "unclosed left parenthesis" in message)
        }

    @Test
    fun `an unknown data source is not found`() =
        runTest {
            assertEquals(StackError.NotFound, metrics(".*", source = "unknown").error())
        }

    private suspend fun names(matches: List<String>) =
        queries.names(profile = profile, source = source, matches = matches, range = range)

    private suspend fun metrics(
        pattern: String,
        source: String = this.source,
        range: TimeRange = this.range,
    ) = queries.metrics(profile = profile, source = source, pattern = pattern, range = range)

    private suspend fun jobs(
        matches: List<String>,
        range: TimeRange = this.range,
    ) = queries.values(profile = profile, source = source, label = "job", matches = matches, range = range)

    private suspend fun result(expression: String) =
        queries.result(profile = profile, source = source, expression = expression, at = now)

    private fun <T> Outcome<T>.value() =
        (this as? Outcome.Success)?.value ?: throw AssertionError("The call gave $this")

    private fun Outcome<*>.error() = (this as Outcome.Failure).error
}

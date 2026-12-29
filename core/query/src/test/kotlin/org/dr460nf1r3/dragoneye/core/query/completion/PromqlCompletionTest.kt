package org.dr460nf1r3.dragoneye.core.query.completion

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakePromqlCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * The `^` is the cursor.
 *
 * Some tests are ported from
 * `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.test.ts`
 * of the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
class PromqlCompletionTest {
    private val catalog =
        FakePromqlCatalog().apply {
            metrics["http_requests_total"] = MetricMetadata(type = "counter", help = "Requests.")
            metrics["job:up:sum"] = MetricMetadata(type = "", help = "")
            metrics["metric.with.dots"] = MetricMetadata(type = "gauge", help = "")
            labels["__name__"] = listOf("up")
            labels["job"] = listOf("node-1", """a "b"\c""")
            labels["k8s.pod"] = listOf("x")
        }
    private val sessions = FakeSessions().apply { setState(SAMPLE_PROFILE.id, signedInAs("dragon")) }
    private val completion = PromqlCompletion(catalog, FakeProfileOwners(sessions))
    private val history = List(12) { "query_$it" }

    @Test
    fun `an empty query has the history, then the functions, then the metrics`() =
        runTest {
            val entries = complete("^").entries

            assertEquals(history.take(10), entries.filter { it.kind == Kind.HISTORY }.map { it.label })
            val order = listOf(Kind.HISTORY, Kind.FUNCTION, Kind.METRIC)
            assertEquals(entries.sortedBy { order.indexOf(it.kind) }, entries)
            assertEquals(catalog.metrics.keys.toList(), entries.filter { it.kind == Kind.METRIC }.map { it.label })
            assertEquals(89, entries.count { it.kind == Kind.FUNCTION })
        }

    @Test
    fun `sends the typed word and offers what has it`() =
        runTest {
            val list = complete("sum(requests^)")

            assertEquals("metrics(requests)", catalog.requests.first())
            assertEquals(listOf("http_requests_total"), list.entries.map { it.label })
            assertEquals("counter" to "Requests.", list.entries.single().let { it.detail to it.documentation })
        }

    @Test
    fun `puts an entry that starts with the word first`() =
        runTest {
            val labels = complete("rate^").entries.map { it.label }

            assertEquals(listOf("rate", "irate"), labels)
        }

    @Test
    fun `a short word asks for metrics only when the user wants the list`() =
        runTest {
            assertEquals(setOf(Kind.FUNCTION), complete("ht^").entries.map { it.kind }.toSet() + Kind.FUNCTION)
            assertEquals(emptyList<String>(), catalog.requests)

            val asked = complete("ht^", isManual = true)

            assertTrue("http_requests_total" in asked.entries.map { it.label })
        }

    @Test
    fun `loads the descriptions of the metrics one time`() =
        runTest {
            complete("sum(^)")
            complete("sum(^)")

            assertEquals(1, catalog.requests.count { it == "metadata" })

            sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))
            complete("sum(^)")
            assertEquals("Another user can see other metrics", 2, catalog.requests.count { it == "metadata" })
        }

    @Test
    fun `a metric with dots gets braces and the cursor stays in them`() =
        runTest {
            assertEdit("sum(met^)", entry = "metric.with.dots", expected = """sum({"metric.with.dots"^})""")
        }

    /** The editor of Grafana writes `job:job:up:sum` here. */
    @Test
    fun `an entry replaces a word with colons`() =
        runTest {
            assertEdit("sum(job:up^)", entry = "job:up:sum", expected = "sum(job:up:sum^)")
        }

    @Test
    fun `offers the labels that the selector does not have`() =
        runTest {
            val list = complete("""up{job="node",^}""")

            assertEquals("""labelNames({job="node",__name__="up"})""", catalog.requests.single())
            assertEquals(listOf("k8s.pod"), list.entries.map { it.label })
            assertTrue(list.entries.single().isOpen)
            assertEdit("up{^}", entry = "job", expected = "up{job=^}")
            assertEdit("up{^}", entry = "k8s.pod", expected = """up{"k8s.pod"=^}""")
        }

    /** The editor of Grafana keeps the list from before the first letter, so its rules have no such place. */
    @Test
    fun `offers the labels for a name that is half written`() =
        runTest {
            assertEdit("up{jo^}", entry = "job", expected = "up{job=^}")
            assertEquals("""labelNames({__name__="up"})""", catalog.requests.single())
            assertEdit("up{j^b}", entry = "job", expected = "up{job=^}")
            assertEdit("""up{a="1", jo^}""", entry = "job", expected = """up{a="1", job=^}""")
            assertEdit("""up{jo^, a="1"}""", entry = "job", expected = """up{job=^, a="1"}""")
            assertEdit("sum(rate(up{jo^}[5m]))", entry = "job", expected = "sum(rate(up{job=^}[5m]))")
            assertEdit("{jo^}", entry = "job", expected = "{job=^}")
        }

    @Test
    fun `offers no label name after a value without a comma`() =
        runTest {
            assertEquals(emptyList<String>(), complete("""up{job="a" k^}""").entries.map { it.label })
        }

    @Test
    fun `a label name between quotes does not get a second pair`() =
        runTest {
            assertEdit("""{"up", "k8s^"}""", entry = "k8s.pod", expected = """{"up", "k8s.pod"=^}""")
        }

    @Test
    fun `offers the labels of an aggregation without an operator`() =
        runTest {
            assertEdit("sum by (j^) (up)", entry = "job", expected = "sum by (job^) (up)")
            assertEquals("""labelNames({__name__="up"})""", catalog.requests.first())
        }

    @Test
    fun `offers the values of a label`() =
        runTest {
            assertEdit("""up{a="1",job=^}""", entry = "node-1", expected = """up{a="1",job="node-1"^}""")
            assertEquals("""labelValues(job, {a="1",__name__="up"})""", catalog.requests.first())
            assertEdit("""up{job="node-^x"}""", entry = "node-1", expected = """up{job="node-1^"}""")
            assertEdit("""up{job="^"}""", entry = """a "b"\c""", expected = """up{job="a \"b\"\\c^"}""")
        }

    @Test
    fun `a label name in quotes loses them in the request`() =
        runTest {
            complete("""up{"k8s.pod"=^}""")

            assertEquals("""labelValues(k8s.pod, {__name__="up"})""", catalog.requests.single())
        }

    @Test
    fun `offers durations and keywords without a request`() =
        runTest {
            assertEquals("\$__interval", complete("up[^]").entries.first().label)
            assertEquals(listOf("anchored", "smoothed"), complete("rate(up[5m] ^)").entries.map { it.label })
            assertEquals(listOf("smoothed"), complete("rate(up[5m] smoo^)").entries.map { it.label })
            assertEquals(emptyList<String>(), catalog.requests)
        }

    @Test
    fun `nothing fits after a value`() =
        runTest {
            assertEquals(CompletionList(11, 11, emptyList()), complete("""up{job="a" ^}"""))
        }

    @Test
    fun `without the stack there are still functions`() =
        runTest {
            catalog.error = StackError.SignedOut

            val list = complete("sum(rat^)")

            assertEquals(StackError.SignedOut, list.error)
            assertEquals(listOf("rate", "irate"), list.entries.map { it.label }.take(2))
        }

    @Test
    fun `escapes control characters in a selector`() =
        runTest {
            complete("""{a="x${'\t'}y${'\u0001'}",^}""")

            assertEquals("""labelNames({a="x\ty\x01"})""", catalog.requests.single())
        }

    private suspend fun assertEdit(
        marked: String,
        entry: String,
        expected: String,
    ) {
        val query = marked.replace(oldValue = "^", newValue = "")
        val list = complete(marked)

        val edit = list.insert(list.entries.single { it.label == entry }, query)

        assertEquals(expected, edit.query.replaceRange(edit.cursor, edit.cursor, "^"))
    }

    private suspend fun complete(
        marked: String,
        isManual: Boolean = false,
    ) = completion.complete(
        SAMPLE_PROFILE,
        CompletionRequest(
            query = marked.replace(oldValue = "^", newValue = ""),
            cursor = marked.indexOf('^'),
            range = TimeRange(start = Instant.ofEpochSecond(0), end = Instant.ofEpochSecond(60)),
            history = history,
            isManual = isManual,
        ),
    )
}

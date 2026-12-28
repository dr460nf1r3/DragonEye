package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.allPages
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.Clock
import java.time.Duration

private const val MISSING = """{job="missing"}"""

/** Reads the known lines of `dev/stack/loki-lines.json` with each role. */
@RunWith(Parameterized::class)
class ProxyLogSourceStackTest(
    user: StackUser,
) {
    private val source = ProxyLogSource(StackHttp(user), ParserThreads())
    private val now = Clock.systemUTC().instant()

    // The lines are as old as the stack, which can run for some days.
    private val range = TimeRange(start = now - Duration.ofDays(7), end = now)

    @Test
    fun `gives the labels of all streams and of the ones that a selector finds`() =
        runTest {
            val all = labelNames(selector = null).expectSuccess()

            assertTrue("The labels are $all", all.containsAll(listOf("instance", "job", "level")))
            assertEquals(listOf("instance", "job", "service_name"), labelNames(MISSING).expectSuccess())
        }

    @Test
    fun `gives the values of a label`() =
        runTest {
            assertEquals(listOf("missing", "node"), labelValues(label = "job", selector = null))
            assertEquals(listOf("127.0.0.1:9199"), labelValues(label = "instance", selector = MISSING))
            assertEquals(emptyList<String>(), labelValues(label = "level", selector = MISSING))
        }

    @Test
    fun `finds the lines with a text and separates the structured metadata`() =
        runTest {
            val line = lines("""$MISSING |= "refused" | logfmt attempt""").expectSuccess().single()

            assertEquals("""level=error msg="connection refused" attempt=3""", line.text)
            val labels = mapOf("instance" to "127.0.0.1:9199", "job" to "missing", "service_name" to "missing")
            assertEquals(labels, line.stream.labels)
            assertEquals(mapOf("detected_level" to "error", "request_id" to "req-0002"), line.metadata)
            assertEquals(mapOf("attempt" to "3"), line.parsed)
        }

    /** The two lines in the middle have the same time, so one of them would be lost at the border of a page. */
    @Test
    fun `pages with one line and with two lines have all lines`() =
        runTest {
            val attempts = listOf(1, 2).map { """level=warn msg="retry" attempt=$it""" }
            listOf(1, 2, 3, 500).forEach { limit ->
                val paging = source.allPages(TestStack.profile, query(MISSING, limit))

                val texts = paging.lines.map { it.text }
                assertEquals("With $limit lines", 4, texts.size)
                assertTrue("$texts", "connection refused" in texts.first() && "connecting" in texts.last())
                assertEquals(attempts, texts.slice(1..2).sorted())
                assertFalse(paging.hasGap)
            }
        }

    @Test
    fun `pages with lines of more than one stream are in the order of the time`() =
        runTest {
            val lines = source.allPages(TestStack.profile, query("""{job=~".+"}""", limit = 2)).lines

            assertEquals(9, lines.distinct().size)
            assertEquals(lines.map { it.time }.sortedDescending(), lines.map { it.time })
        }

    @Test
    fun `gives the text of Loki for a wrong query`() =
        runTest {
            assertTrue("parse error" in problem("{job="))
            assertTrue("empty-compatible value" in problem("""{job=~".*"}"""))
            assertEquals("The query gives samples and no log lines", problem("count_over_time($MISSING[5m])"))
            val error = (labelNames("{job=") as Outcome.Failure).error
            assertTrue("$error", "parse error" in (error as StackError.QueryFailed).message)
        }

    @Test
    fun `accepts a regular expression with a brace that has no backslash`() =
        runTest {
            val filters = listOf("{", "}", "a{1,").map { LineFilter(it, LineFilter.Operation.MATCHES) }

            filters.forEach { assertTrue("$it", lines("$MISSING $it") is Outcome.Success) }
        }

    @Test
    fun `an unknown data source is not found`() =
        runTest {
            val answer = source.labelNames(TestStack.profile, source = "unknown", range = range)

            assertEquals(Outcome.Failure(StackError.NotFound), answer)
        }

    private suspend fun problem(expression: String): String =
        ((lines(expression) as Outcome.Failure).error as StackError.QueryFailed).message

    private suspend fun lines(expression: String): Outcome<List<LogLine>> =
        when (val page = source.lines(TestStack.profile, query(expression)).single()) {
            is Outcome.Success -> Outcome.Success(page.value.lines)
            is Outcome.Failure -> page
        }

    private suspend fun labelNames(selector: String?) =
        source.labelNames(profile = TestStack.profile, source = "loki", range = range, selector = selector)

    private suspend fun labelValues(
        label: String,
        selector: String?,
    ): List<String> {
        val values =
            source.labelValues(
                profile = TestStack.profile,
                source = "loki",
                label = label,
                range = range,
                selector = selector,
            )
        return values.expectSuccess()
    }

    private fun query(
        expression: String,
        limit: Int = LogQuery.DEFAULT_LIMIT,
    ) = LogQuery(source = "loki", expression = expression, range = range, limit = limit)

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun users(): List<StackUser> = StackUser.entries
    }
}

package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.filterFor
import org.dr460nf1r3.dragoneye.core.logs.logql.filterOut
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** The steps of the log screen, with the known lines of `dev/stack/loki-lines.json`. */
class LogRunsStackTest {
    private val runs = LogRuns(ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads()))
    private val now = Clock.systemUTC().instant()
    private val node = BuilderQuery(listOf(LabelMatcher(name = "job", value = "node"))).toString()

    @Test
    fun `the builder finds the lines of a job`() =
        runTest {
            assertEquals(5, run(backgroundScope, node).texts().size)
        }

    @Test
    fun `the filters of a label and of the metadata find their lines`() =
        runTest {
            val warnings =
                checkNotNull(filterFor(query = node, label = "level", value = "warn", place = FilterPlace.SELECTOR))
            assertTrue("disk almost full" in run(backgroundScope, warnings).texts().single())

            val detected =
                checkNotNull(
                    filterFor(query = node, label = "detected_level", value = "error", place = FilterPlace.PIPELINE),
                )
            assertTrue("disk read failed" in run(backgroundScope, detected).texts().single())

            val others =
                checkNotNull(filterOut(query = node, label = "level", value = "info", place = FilterPlace.SELECTOR))
            assertEquals(2, run(backgroundScope, others).texts().size)
        }

    /** Two lines have the same time, and the border of the first page is between them. */
    @Test
    fun `the older lines follow without a lost and without a repeated one`() =
        runTest {
            var shown = run(backgroundScope, """{job="missing"}""", limit = 2)
            assertEquals(2, shown.texts().size)
            while (shown.answer?.hasOlder == true) {
                runs.loadOlder(backgroundScope)
                shown = ended()
            }

            assertEquals(4, shown.texts().size)
            assertEquals(
                listOf("attempt=1", "attempt=2"),
                shown
                    .texts()
                    .slice(1..2)
                    .map { it.takeLast(9) }
                    .sorted(),
            )
            assertEquals(false, shown.answer?.run { paging.hasGap })
        }

    @Test
    fun `an error has the text of Loki and keeps the lines`() =
        runTest {
            run(backgroundScope, node)
            val failed = run(backgroundScope, "{job=")

            assertTrue("parse error" in checkNotNull(failed.problem as? StackError.QueryFailed).message)
            assertEquals(5, failed.texts().size)
        }

    private suspend fun run(
        scope: CoroutineScope,
        expression: String,
        limit: Int = LogQuery.DEFAULT_LIMIT,
    ): LogResult {
        val range = TimeRange(start = now - Duration.ofDays(7), end = now)
        val query = LogQuery(source = "loki", expression = expression, range = range, limit = limit)
        runs.start(scope = scope, profile = TestStack.profile) { query }
        return ended()
    }

    private suspend fun ended(): LogResult = runs.result.first { !it.isRunning && !it.isLoadingOlder }

    private fun LogResult.texts() = answer?.lines.orEmpty().map { it.line.text }
}

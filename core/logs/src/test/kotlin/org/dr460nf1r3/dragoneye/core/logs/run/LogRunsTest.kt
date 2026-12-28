package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LogRunsTest {
    private val start = Instant.parse("2026-12-01T12:00:00Z")
    private val source = FakeLogSource().apply { stored += List(5) { lineAt(it) } }
    private var isStuck = false
    private val threads = StandardTestDispatcher()
    private val runs = LogRuns(StuckSource(), threads)
    private val texts: List<String>?
        get() =
            runs.result.value.answer
                ?.run { lines.map { it.line.text } }

    @Test
    fun `a run shows the newest lines, and the older ones follow page by page`() =
        test {
            runs.start(this, SAMPLE_PROFILE) { query(limit = 2) }
            assertEquals(LogResult(isRunning = true), runs.result.value)
            runCurrent()
            assertEquals(listOf("4", "3"), texts)

            runs.loadOlder(this)
            assertEquals(true, runs.result.value.isLoadingOlder)
            runCurrent()
            assertEquals(listOf("4", "3", "2", "1"), texts)

            runs.loadOlder(this)
            runCurrent()
            assertEquals(listOf("4", "3", "2", "1", "0"), texts)
            assertEquals(
                false,
                runs.result.value.answer
                    ?.hasOlder,
            )
            assertEquals(false, runs.result.value.isLoadingOlder)
        }

    @Test
    fun `the end of the list asks one time, also when it is shown again while the page loads`() =
        test {
            finish(query(limit = 2))

            repeat(3) { runs.loadOlder(this) }
            runCurrent()

            assertEquals(2, source.queries.size)
        }

    @Test
    fun `nothing older loads without an answer or behind the last line`() =
        test {
            runs.loadOlder(this)
            finish(query(limit = 10))
            runs.loadOlder(this)
            runCurrent()

            assertEquals(1, source.queries.size)
        }

    @Test
    fun `a failed run keeps the lines from before`() =
        test {
            finish(query())
            source.failure = StackError.QueryFailed("parse error")
            finish(query())

            assertEquals(5, texts?.size)
            assertEquals(source.failure, runs.result.value.problem)
            assertEquals(false, runs.result.value.isRunning)

            source.failure = null
            runs.start(this, SAMPLE_PROFILE) { query() }
            assertNull("A new run has no error yet", runs.result.value.problem)
        }

    @Test
    fun `a failed older page keeps the list, and the next try goes on`() =
        test {
            finish(query(limit = 3))
            source.failure = StackError.Unreachable
            runs.loadOlder(this)
            runCurrent()

            assertEquals(StackError.Unreachable, runs.result.value.olderProblem)
            assertNull(runs.result.value.problem)
            assertEquals(3, texts?.size)

            source.failure = null
            runs.loadOlder(this)
            assertNull(runs.result.value.olderProblem)
            runCurrent()
            assertEquals(5, texts?.size)
        }

    @Test
    fun `the error of a run stays while the list from before continues`() =
        test {
            finish(query(limit = 3))
            source.failure = StackError.QueryFailed("parse error")
            finish(query())
            val problem = source.failure
            source.failure = null

            runs.loadOlder(this)
            runCurrent()

            assertEquals(5, texts?.size)
            assertEquals(problem, runs.result.value.problem)
        }

    @Test
    fun `a new run ends the one before, and its page never arrives`() =
        test {
            finish(query(limit = 2))
            runs.loadOlder(this)
            runs.start(this, SAMPLE_PROFILE) { query(limit = 1) }
            assertEquals(false, runs.result.value.isLoadingOlder)
            runCurrent()

            assertEquals(listOf("4"), texts)
        }

    @Test
    fun `each run has its own number, so the list can go to its start`() =
        test {
            finish(query(limit = 2))
            val first = runs.result.value.answer
            runs.loadOlder(this)
            runCurrent()
            assertEquals(
                first?.number,
                runs.result.value.answer
                    ?.number,
            )

            finish(query(limit = 2))

            assertEquals(
                first?.run { number + 1 },
                runs.result.value.answer
                    ?.number,
            )
        }

    @Test
    fun `a stop keeps the lines from before`() =
        test {
            finish(query())
            isStuck = true
            runs.start(this, SAMPLE_PROFILE) { query() }
            runCurrent()

            runs.stop()
            runCurrent()

            assertEquals(false, runs.result.value.isRunning)
            assertEquals(5, texts?.size)
        }

    @Test
    fun `nothing stays of another profile`() =
        test {
            finish(query())
            runs.forget()
            assertEquals(LogResult(), runs.result.value)

            isStuck = true
            runs.start(this, SAMPLE_PROFILE) { query() }
            runCurrent()
            runs.forget()
            runCurrent()
            assertEquals(LogResult(), runs.result.value)
        }

    private fun test(steps: suspend TestScope.() -> Unit) = runTest(threads, testBody = steps)

    private fun TestScope.finish(query: LogQuery) {
        runs.start(this, SAMPLE_PROFILE) { query }
        runCurrent()
    }

    private fun lineAt(second: Int) =
        LogLine(start.plusSeconds(second.toLong()), text = "$second", stream = LogStream(mapOf("job" to "node")))

    private fun query(limit: Int = LogQuery.DEFAULT_LIMIT) =
        LogQuery(
            source = "loki",
            expression = """{job="node"}""",
            range = TimeRange(start = start, end = start.plusSeconds(60)),
            limit = limit,
        )

    /** Never answers while [isStuck]. */
    private inner class StuckSource : LogSource by source {
        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> = if (isStuck) flow { awaitCancellation() } else source.lines(profile, query)
    }
}

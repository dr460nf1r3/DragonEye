package org.dr460nf1r3.dragoneye.core.logs.surrounding

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class SurroundingRunsTest {
    private val now = Instant.parse("2026-12-20T12:00:00Z")
    private val noon = now - Duration.ofDays(2)
    private val stream = LogStream(mapOf("job" to "node", "host" to "web-1"))
    private val source = FakeLogSource()
    private val threads = StandardTestDispatcher()
    private var failing: Direction? = null
    private val runs = SurroundingRuns(FailingSource(), Clock.fixed(now, ZoneOffset.UTC), threads)
    private val lines get() = checkNotNull(runs.result.value.lines)
    private val texts get() = lines.lines.map { it.line.text }

    private val LogQuery.isBackward get() = direction == Direction.BACKWARD

    @Test
    fun `the open line is between the newer and the older lines of its stream`() =
        test {
            source.stored += (0..4).map { line("$it", at = it) }

            open(line("2", at = 2))

            assertEquals(listOf("4", "3", "2", "1", "0"), texts)
            assertEquals("2", openText())
            assertEquals(2, lines.middle)
            assertEquals(setOf("""{job="node", host="web-1"}"""), source.queries.map { it.expression }.toSet())
            assertEquals(listOf(null, null), listOf(lines.newer.next, lines.older.next))
        }

    /** The two requests meet at the open line, and Loki has the start of a range in it, but not its end. */
    @Test
    fun `no line is missing or double, for any place of the lines and of the open one`() =
        test {
            repeat(200) { seed ->
                val random = Random(seed)
                source.stored.clear()
                source.stored += List(random.nextInt(from = 1, until = 500)) { line("$it", at = random.nextInt(6)) }
                val opened = source.stored.random(random)

                open(opened)
                loadAll()

                val case = "Seed $seed"
                assertEquals(case, source.stored.map { it.text }.sorted(), texts.sorted())
                assertEquals(case, texts.size, lines.lines.distinctBy { it.key }.size)
                assertEquals(case, lines.openKey, lines.lines[lines.middle].key)
                assertEquals(case, opened.text, openText())
                assertTrue(case, lines.gaps.isEmpty())
            }
        }

    @Test
    fun `each time can have more lines than a page, before, at and after the open one`() =
        test {
            val count = 3 * SurroundingRuns.PAGE + 1
            source.stored += (0..2).flatMap { at -> List(count) { line("$at-$it", at = at) } }

            for (opened in listOf("1-0", "1-${SurroundingRuns.PAGE}", "1-${count - 1}")) {
                open(line(opened, at = 1))
                assertEquals(opened, openText())
                loadAll()

                assertEquals(opened, openText())
                assertEquals(opened, source.stored.map { it.text }.sorted(), texts.sorted())
                val times = lines.lines.map { it.line.time }
                assertEquals(opened, times.sortedDescending(), times)
                assertEquals(opened, texts.size, lines.lines.distinctBy { it.key }.size)
                assertTrue(opened, lines.gaps.isEmpty())
            }
        }

    /** The metadata of two equal lines tells them apart, for example the ID of a request. */
    @Test
    fun `the open line is found by its text and its metadata`() =
        test {
            val same = listOf("a", "b").map { line("same", at = 1).copy(metadata = mapOf("request_id" to it)) }
            source.stored += same + line("other", at = 1)

            open(same.last())
            assertEquals(same.last(), openLine())

            open(same.last().copy(text = "changed by a line_format"))
            assertEquals("Without its text", same.last(), openLine())
        }

    @Test
    fun `a page at one end keeps the keys of the lines that are there`() =
        test {
            source.stored += List(500) { line("same", at = it / 250) }
            open(line("same", at = 0))
            val before = lines.lines.map { it.key }

            runs.load(this, Direction.FORWARD)
            runs.load(this, Direction.BACKWARD)
            assertTrue(runs.result.value.run { newer.isLoading && older.isLoading })
            source.queries.clear()
            Direction.entries.forEach { runs.load(this, it) }
            runCurrent()
            assertEquals("A second call while a page loads", 2, source.queries.size)

            val after = lines.lines.map { it.key }
            assertEquals(before, after.dropWhile { it != before.first() }.take(before.size))
            assertEquals(400, after.size)
        }

    /** An older Loki puts the labels of a parser and the metadata into the labels of the stream. */
    @Test
    fun `the selector has only labels that Loki knows`() =
        test {
            source.stored += line("a", at = 1)
            val parsed = LogStream(stream.labels + ("status" to "504"))

            open(line("a", at = 1).copy(stream = parsed))
            assertEquals("""{job="node", host="web-1"}""", lines.selector)

            open(line("a", at = 1).copy(stream = LogStream(mapOf("status" to "504"))))
            assertEquals(SurroundingResult(isWithoutStream = true), runs.result.value)
        }

    @Test
    fun `an error of the newer lines leaves the open one, and the next try continues`() =
        test {
            source.stored += (0..3).map { line("$it", at = it) }
            failing = Direction.FORWARD

            open(line("1", at = 1))
            assertEquals(listOf("1", "0"), texts)
            assertEquals(StackError.Unreachable, runs.result.value.newer.problem)

            failing = null
            runs.load(this, Direction.FORWARD)
            runCurrent()
            assertEquals(listOf("3", "2", "1", "0"), texts)
            assertNull(runs.result.value.newer.problem)
        }

    @Test
    fun `an error of the first older lines is the one of the screen`() =
        test {
            source.stored += line("1", at = 1)
            failing = Direction.BACKWARD

            open(line("1", at = 1))

            assertEquals(SurroundingResult(problem = StackError.Unreachable), runs.result.value)
        }

    @Test
    fun `the ranges are limited, and the newer lines end at the current time`() =
        test {
            source.stored += line("a", at = 0)

            open(line("a", at = 0))
            assertTrue(lines.isUntilNow)
            assertEquals(
                noon - Duration.ofDays(7),
                source.queries.single { it.isBackward }.run { range.start },
            )

            val old = line("old", at = 0).copy(time = now - Duration.ofDays(30))
            source.stored += old
            open(old)
            assertFalse(lines.isUntilNow)
            val expected = TimeRange(start = old.time.plusNanos(1), end = old.time + Duration.ofDays(7))
            assertEquals(expected, source.queries.last { !it.isBackward }.range)
        }

    @Test
    fun `forgotten lines do not come back`() =
        test {
            source.stored += line("a", at = 0)
            runs.open(this, SAMPLE_PROFILE, LinePlace("loki", line("a", at = 0)))

            runs.forget()
            runCurrent()

            assertEquals(SurroundingResult(), runs.result.value)
        }

    @Test
    fun `the place of a line has no text of it`() {
        val secret = line("password=example", at = 0).copy(metadata = mapOf("user" to "example-user"))

        val stored = Json.encodeToString(LinePlace("loki", secret))

        assertFalse(stored, stored.contains("example"))
        assertEquals(LinePlace("loki", secret), Json.decodeFromString<LinePlace>(stored))
    }

    private fun openLine(): LogLine? = lines.run { lines.find { it.key == openKey } }?.line

    private fun openText(): String? = openLine()?.text

    private fun TestScope.open(line: LogLine) {
        source.queries.clear()
        runs.open(this, SAMPLE_PROFILE, LinePlace("loki", line))
        runCurrent()
    }

    private fun TestScope.loadAll() {
        while (lines.newer.next != null || lines.older.next != null) {
            Direction.entries.forEach { runs.load(this, it) }
            runCurrent()
        }
    }

    private fun line(
        text: String,
        at: Int,
    ) = LogLine(time = noon.plusNanos(at.toLong()), text = text, stream = stream)

    private fun test(steps: suspend TestScope.() -> Unit) = runTest(threads) { steps() }

    private inner class FailingSource : LogSource by source {
        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> =
            if (query.direction == failing) {
                flowOf(Outcome.Failure(StackError.Unreachable))
            } else {
                source.lines(profile, query)
            }
    }
}

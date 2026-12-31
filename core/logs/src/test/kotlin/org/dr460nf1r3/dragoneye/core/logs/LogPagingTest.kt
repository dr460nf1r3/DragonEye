package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.allPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

/** `LogSourceContract` also has tests for the paging, which run with the fake and with Loki. */
class LogPagingTest {
    private val start = Instant.parse("2026-12-01T12:00:00Z")
    private val stream = LogStream(mapOf("job" to "node"))

    @Test
    fun `the next page repeats the oldest time and has room for the lines that the list shows`() {
        val first = LogPaging(query(limit = 3))
        assertEquals(query(limit = 3), first.next)

        val second = first.with(LogPage(listOf(line("a", 9), line("b", 7), line("c", 7)), limit = 3))

        assertEquals(query(limit = 5, until = 8), second.next)
    }

    /** Loki gives the lines of one time in another order when the request is another one. */
    @Test
    fun `no line is lost or doubled for any place of the lines and any limit`() =
        runTest {
            repeat(300) { seed ->
                val random = Random(seed)
                val lines = List(random.nextInt(40)) { line("$it", at = random.nextInt(12)) }
                val limit = random.nextInt(from = 1, until = 12)
                val query = query(limit).copy(direction = Direction.entries.random(random))
                val paging = shufflingSource(lines, maximum = 40, random).allPages(SAMPLE_PROFILE, query)

                val case = "Seed $seed with ${lines.size} lines, the limit $limit and ${query.direction}"
                assertEquals(case, lines.sortedBy { it.text }, paging.lines.sortedBy { it.text })
                assertEquals(case, paging.lines.map { it.time }.sortedDescending(), paging.lines.map { it.time })
                assertEquals(case, listOf(false, false), listOf(paging.hasGap, paging.isFull))
            }
        }

    /** The list may only lose lines of a time that fills a whole page of the server, and it then says so. */
    @Test
    fun `no line is doubled, and only a time that fills a page loses lines`() =
        runTest {
            repeat(1_000) { seed ->
                val random = Random(seed)
                val lines = List(random.nextInt(40)) { line("${random.nextInt(3)}", at = random.nextInt(8)) }
                val maximum = random.nextInt(from = 1, until = 8)
                val limit = random.nextInt(from = 1, until = 12)
                val query = query(limit).copy(direction = Direction.entries.random(random))
                val paging = shufflingSource(lines, maximum, random).allPages(SAMPLE_PROFILE, query)

                val case = "Seed $seed with ${lines.size} lines, $limit of $maximum in a page and ${query.direction}"
                val lost = lines.toMutableList().apply { paging.lines.forEach { assertTrue(case, remove(it)) } }
                val full = lines.groupBy { it.time }.filterValues { it.size >= maximum }.keys
                assertEquals(case, emptySet<Instant>(), lost.map { it.time }.toSet() - full)
                assertTrue(case, lost.isEmpty() || paging.hasGap)
                assertTrue(case, full.isNotEmpty() || !paging.hasGap)
            }
        }

    /** A `line_format` can write the same text for each line of a stream. */
    @Test
    fun `equal lines stay as many as they are`() =
        runTest {
            val lines = List(5) { line("same", at = 4) } + line("same", at = 3)

            assertEquals(lines, sourceOf(lines).allPages(SAMPLE_PROFILE, query(limit = 2)).lines)
        }

    @Test
    fun `the list asks for the maximum of the server after its first answer`() =
        runTest {
            val source = sourceOf(List(10) { line("$it", at = it) }, maximum = 4)

            val paging = source.allPages(SAMPLE_PROFILE, query(limit = 6))

            assertEquals(10, paging.lines.size)
            assertEquals(listOf(6, 4, 4, 4), source.queries.map { it.limit })
        }

    @Test
    fun `a time with too many lines at the start of the range ends the list`() =
        runTest {
            val source = sourceOf(List(5) { line("$it", at = 0) }, maximum = 3)

            val paging = source.allPages(SAMPLE_PROFILE, query(limit = 3))

            assertEquals(listOf(3, true), listOf(paging.lines.size, paging.hasGap))
        }

    @Test
    fun `the gap is behind the lines of the time that has too many`() =
        runTest {
            val paging = sourceOf(crowdedTime(), maximum = 3).allPages(SAMPLE_PROFILE, query(limit = 3))

            assertEquals(listOf("new", "0", "1", "2", "old"), paging.lines.map { it.text })
            val gap = LogGap(above = 4, time = start.plusNanos(5), reason = LogGap.Reason.SameTime)
            assertEquals(listOf(gap), paging.gaps)
        }

    @Test
    fun `the next newer page starts at the newest line and has room for it`() {
        val newer = query(limit = 3).copy(direction = Direction.FORWARD)
        val list = LogPaging(newer).with(LogPage(listOf(line("c", 9), line("b", 7), line("a", 7)), limit = 3))
        assertEquals(
            newer.copy(range = TimeRange(start = start.plusNanos(9), end = start.plusNanos(100)), limit = 4),
            list.next,
        )

        val next = list.with(LogPage(listOf(line("d", 11), line("c", 9)), limit = 4))

        assertEquals(listOf("d", "c", "b", "a"), next.lines.map { it.text })
        assertNull(next.next)
    }

    @Test
    fun `the gap of the newer lines is above the lines of the time that has too many`() =
        runTest {
            val query = query(limit = 3).copy(direction = Direction.FORWARD)

            val paging = sourceOf(crowdedTime(), maximum = 3).allPages(SAMPLE_PROFILE, query)

            assertEquals(listOf("new", "2", "3", "4", "old"), paging.lines.map { it.text })
            assertEquals(listOf(1), paging.gaps.map { it.above })
        }

    @Test
    fun `a full list keeps the lines at its start in both directions`() {
        val lines = List(5) { line("$it", at = 9 - it) }
        val kept =
            Direction.entries.map { direction ->
                val query = query(limit = 5).copy(direction = direction)
                val paging =
                    LogPaging(query, LogCapacity(lines = 3, characters = 1_000)).with(LogPage(lines, limit = 6))
                assertEquals(true, paging.isFull)
                paging.lines.joinToString { it.text }
            }

        assertEquals(listOf("0, 1, 2", "2, 3, 4"), kept)
    }

    @Test
    fun `a range without lines has one page`() {
        val paging = LogPaging(query(limit = 3)).with(LogPage(emptyList(), limit = 3))

        assertEquals(listOf(null, false, false), listOf(paging.next, paging.hasGap, paging.isFull))
    }

    @Test
    fun `a full list asks for no older lines`() {
        val lines = List(LogCapacity.WHOLE.lines + 1) { line("$it", at = 99) }

        assertFullness(isFull = false, lines.take(LogCapacity.WHOLE.lines), limit = LogCapacity.WHOLE.lines + 1)
        assertFullness(isFull = true, lines.take(LogCapacity.WHOLE.lines), limit = LogCapacity.WHOLE.lines)
        assertFullness(isFull = true, lines, limit = LogCapacity.WHOLE.lines + 2)
    }

    @Test
    fun `a list of long lines is full at the total size, and it has at least one line`() {
        val third = "x".repeat(LogCapacity.WHOLE.characters / 3 - 10)
        val lines = List(5) { line(third, at = 9 - it) }
        val first = LogPaging(query(limit = 2)).with(LogPage(lines.take(2), limit = 2))
        assertEquals(false, first.isFull)

        val second = first.with(LogPage(lines.drop(1), limit = 3))
        assertEquals(listOf(3, true, null), listOf(second.lines.size, second.isFull, second.next))

        val single = LogPaging(query(limit = 2)).with(LogPage(listOf(line(third.repeat(4), at = 9)), limit = 2))
        assertEquals(listOf(1, false), listOf(single.lines.size, single.isFull))
    }

    @Test
    fun `the labels of a line count for the size`() {
        val large = mapOf("trace" to "x".repeat(LogCapacity.WHOLE.characters / 2))
        val lines = listOf(line("a", at = 9).copy(metadata = large), line("b", at = 8).copy(parsed = large))

        val paging = LogPaging(query(limit = 2)).with(LogPage(lines, limit = 2))

        assertEquals(listOf(1, true), listOf(paging.lines.size, paging.isFull))
    }

    /** Each page has its own objects for the streams, also for a stream of the page before it. */
    @Test
    fun `the labels of a stream count once for each page`() {
        val value = "x".repeat(LogCapacity.WHOLE.characters / 5)

        fun page(at: Int): List<LogLine> {
            val large = LogStream(mapOf("job" to value))
            return List(2) { line("$it", at = at - it).copy(stream = large) }
        }

        val first = LogPaging(query(limit = 2)).with(LogPage(page(at = 90), limit = 2))
        val pages = (1..5).runningFold(first) { paging, page -> paging.with(LogPage(page(90 - 2 * page), limit = 2)) }

        assertEquals(listOf(2, 4, 6, 8, 8, 8), pages.map { it.lines.size })
        assertEquals(listOf(false, false, false, false, true, true), pages.map { it.isFull })
    }

    private fun assertFullness(
        isFull: Boolean,
        lines: List<LogLine>,
        limit: Int,
    ) {
        val paging = LogPaging(query(limit)).with(LogPage(lines, limit))
        assertEquals(isFull, paging.isFull)
        assertEquals(LogCapacity.WHOLE.lines, paging.lines.size)
        assertNull(paging.next)
    }

    private fun sourceOf(
        lines: List<LogLine>,
        maximum: Int = 5_000,
    ) = FakeLogSource(maximum).apply { stored += lines }

    private fun shufflingSource(
        lines: List<LogLine>,
        maximum: Int,
        random: Random,
    ): LogSource {
        val source = sourceOf(lines, maximum)
        return object : LogSource by source {
            override fun lines(
                profile: Profile,
                query: LogQuery,
            ) = source.also { it.stored.shuffle(random) }.lines(profile, query)
        }
    }

    private fun line(
        text: String,
        at: Int,
    ) = LogLine(time = start.plusNanos(at.toLong()), text = text, stream = stream)

    private fun query(
        limit: Int,
        until: Long = 100,
    ) = LogQuery(
        source = "loki",
        expression = """{job="node"}""",
        range = TimeRange(start = start, end = start.plusNanos(until)),
        limit = limit,
    )

    private fun crowdedTime() = listOf(line("new", at = 9)) + List(5) { line("$it", at = 5) } + line("old", at = 1)
}

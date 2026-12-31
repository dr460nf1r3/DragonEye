package org.dr460nf1r3.dragoneye.core.logs

import org.dr460nf1r3.dragoneye.core.logs.LogGap.Reason
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** The lines of a live tail in the list of a query. */
class NewerLinesTest {
    private val start = Instant.parse("2026-12-01T12:00:00Z")
    private val stream = LogStream(mapOf("job" to "node"))
    private val query =
        LogQuery(source = "loki", expression = "{}", range = TimeRange(start, start.plusSeconds(100)), limit = 2)

    @Test
    fun `new lines are first, and a late one goes to its place`() {
        val list = page(line("d", 4), line("b", 2)).withNewer(listOf(line("c", 3), line("e", 5)))

        assertEquals(listOf("e", "d", "c", "b"), list.texts())
        assertEquals("The older lines continue behind the oldest one", start.plusNanos(3), list.next?.run { range.end })
    }

    /** A tail starts at the time of the newest line, so it sends this line again. */
    @Test
    fun `a line that the list has does not come again, and an equal one does`() {
        val same = line("same", 4)
        val list = page(same, line("a", 1))

        assertEquals(listOf("same", "a"), list.withNewer(listOf(same)).texts())
        assertEquals(listOf("other", "same", "same", "a"), list.withNewer(listOf(same, line("other", 4), same)).texts())
        assertEquals(listOf("other"), list.missing(listOf(same, line("other", 4))).map { it.text })
    }

    @Test
    fun `the oldest lines go when the list is full`() {
        val list = page(line("b", 2), line("a", 1))
        val full = list.withNewer(List(LogCapacity.WHOLE.lines - 1) { line("$it", 10 + it) })

        assertEquals(LogCapacity.WHOLE.lines, full.lines.size)
        assertEquals("b", full.lines.last().text)
        assertEquals(true, full.isFull)
        assertNull(full.next)
    }

    @Test
    fun `long lines also push out the oldest ones, and one line always stays`() {
        val half = "x".repeat(LogCapacity.WHOLE.characters / 2 - 100)
        val list = page(line("a", 1)).withNewer(listOf(line(half, 2), line(half, 3)))
        assertEquals(listOf(half, half, "a"), list.texts())

        val next = list.withNewer(listOf(line(half, 4)))
        assertEquals(listOf(start.plusNanos(4), start.plusNanos(3)), next.lines.map { it.time })

        assertEquals(1, next.withNewer(listOf(line(half.repeat(3), 5))).lines.size)
    }

    @Test
    fun `the place of dropped lines stays when other lines come`() {
        val list =
            page(line("b", 9), line("a", 1))
                .withNewer(listOf(line("c", 20)), listOf(DroppedLines(count = 5, since = start.plusNanos(10))))
                .withNewer(listOf(line("d", 30)))

        assertEquals(listOf(LogGap(above = 2, time = start.plusNanos(10), reason = Reason.Dropped(5))), list.gaps)
    }

    @Test
    fun `drops soon after each other are one place, and a later one is another`() {
        val drops = listOf(1 to 0L, 2 to 9L, 4 to 10L).map { (count, at) -> DroppedLines(count, start.plusSeconds(at)) }
        val list = drops.fold(page(line("a", 1))) { paging, dropped -> paging.withNewer(emptyList(), listOf(dropped)) }

        assertEquals(listOf(Reason.Dropped(4), Reason.Dropped(3)), list.gaps.map { it.reason })
    }

    @Test
    fun `the place of dropped lines goes with the last line below it`() {
        val dropped = listOf(DroppedLines(count = 5, since = start))
        val list = page(line("a", 1)).withNewer(emptyList(), dropped)

        val full = list.withNewer(List(LogCapacity.WHOLE.lines) { line("$it", 10 + it) })

        assertEquals(emptyList<LogGap>(), full.gaps)
    }

    @Test
    fun `a list that did not fit between has a place for the missing lines`() {
        val shown = page(line("a", 1))
        val waiting = LogPaging.forTail(query).withNewer(List(LogCapacity.WHOLE.lines) { line("$it", 10 + it) })
        assertEquals(emptyList<LogGap>(), shown.withNewer(waiting).gaps)

        val tooMany = waiting.withNewer(listOf(line("last", 20_000)))

        val expected = LogGap(above = LogCapacity.WHOLE.lines, time = start.plusNanos(11), reason = Reason.Skipped)
        assertEquals(listOf(expected), shown.withNewer(tooMany).gaps)
    }

    private fun page(vararg lines: LogLine) = LogPaging(query).with(LogPage(lines.toList(), limit = lines.size))

    private fun LogPaging.texts() = lines.map { it.text }

    private fun line(
        text: String,
        at: Int,
    ) = LogLine(time = start.plusNanos(at.toLong()), text = text, stream = stream)
}

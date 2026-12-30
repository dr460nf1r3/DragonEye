package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ReadingTest {
    private val now = Instant.parse("2026-12-27T14:00:00Z")
    private val minute = Duration.ofMinutes(1)

    @Test
    fun `a value is current until two refreshes did not come`() {
        assertTrue(read(at = now - Duration.ofMinutes(29)).isCurrentAt(now))
        assertFalse(read(at = now - Duration.ofMinutes(30)).isCurrentAt(now))
    }

    @Test
    fun `a value from the future or with a failure is not current, and no value is not either`() {
        assertTrue(read(at = now + minute).isCurrentAt(now))
        assertFalse(read(at = now + minute + minute).isCurrentAt(now))
        assertFalse(read(at = now).copy(problem = ReadProblem.UNREACHABLE).isCurrentAt(now))
        assertFalse(Reading<Int>().isCurrentAt(now))
    }

    @Test
    fun `a failure keeps the last value and its time, and a success removes the problem`() {
        val failed = read(at = now).next(Outcome.Failure(StackError.Unreachable), now + minute) { value: Int -> value }
        assertEquals(read(at = now).copy(problem = ReadProblem.UNREACHABLE), failed)

        assertEquals(read(value = 8, at = now + minute), failed.next(Outcome.Success(4), now + minute) { it * 2 })
    }

    @Test
    fun `the end of the session removes the value, and a login page in between does not`() {
        val login = Outcome.Failure(StackError.RedirectedToLogin("auth.example.org"))
        assertEquals(1, read(at = now).next(login, now) { value: Int -> value }.last?.value)

        val ended = read(at = now).next(Outcome.Failure(StackError.SignedOut), now) { value: Int -> value }
        assertEquals(Reading<Int>(problem = ReadProblem.SIGNED_OUT), ended)
    }

    /** The server knows the user and gives nothing, so nobody may see the value from before. */
    @Test
    fun `a refusal of the server removes the value, and another failure does not`() {
        val after = { error: StackError -> read(at = now).next(Outcome.Failure(error), now) { value: Int -> value } }

        assertEquals(Reading<Int>(problem = ReadProblem.FAILED), after(StackError.Forbidden("no permission")))
        assertEquals(Reading<Int>(problem = ReadProblem.GONE), after(StackError.NotFound))
        assertEquals(1, after(StackError.Server(status = 500, message = null)).last?.value)
    }

    @Test
    fun `the same value is a repetition only for a time, and not after a change`() {
        val old = read(at = now)

        assertTrue(read(at = now + minute).isRepetitionOf(old, within = minute))
        assertFalse(read(at = now + minute + minute).isRepetitionOf(old, within = minute))
        assertFalse(read(value = 2, at = now).isRepetitionOf(old, within = minute))
        assertFalse(old.copy(problem = ReadProblem.FAILED).isRepetitionOf(old, within = minute))
        assertFalse(old.isRepetitionOf(old = null, within = minute))
    }

    /** The clock of the phone went back, so the shown time would be in the future. */
    @Test
    fun `an older time is no repetition`() {
        assertFalse(read(at = now - minute).isRepetitionOf(read(at = now), within = minute))
    }

    @Test
    fun `an error becomes a problem without the text of the server`() {
        assertEquals(ReadProblem.SIGNED_OUT, StackError.RedirectedToLogin("auth.example.org").toProblem())
        assertEquals(ReadProblem.UNREACHABLE, StackError.LocalNetworkBlocked.toProblem())
        assertEquals(ReadProblem.GONE, StackError.NotFound.toProblem())
        listOf(
            StackError.TransformationsMissing(listOf("spatial")),
            StackError.RegexRefused("/a**/", isSlow = false),
            StackError.SeveralValues("host"),
        ).forEach { assertEquals(ReadProblem.UNSUPPORTED, it.toProblem()) }
        assertEquals(ReadProblem.FAILED, StackError.QueryFailed("db-1 is down").toProblem())
        assertEquals(ReadProblem.FAILED, StackError.Server(status = 500, message = "db-1 is down").toProblem())
    }

    private fun read(
        value: Int = 1,
        at: Instant,
    ) = Reading(Dated(value, at))
}

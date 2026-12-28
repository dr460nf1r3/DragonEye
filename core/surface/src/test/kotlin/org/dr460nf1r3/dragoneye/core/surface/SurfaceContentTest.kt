package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class SurfaceContentTest {
    private val minute = Duration.ofMinutes(1)
    private val none = AlertCounts(emptyMap())

    @Test
    fun `a value is current until two refreshes did not come`() {
        val old = NOW - Duration.ofMinutes(30)

        assertEquals(SurfaceContent.Current(none, old + minute), readAt(none, old + minute).contentAt(NOW))
        assertEquals(SurfaceContent.Stale(none, old, problem = null), readAt(none, old).contentAt(NOW))
    }

    @Test
    fun `a value whose newest refresh failed is stale at once and keeps its time`() {
        val reading = readAt(none).copy(problem = ReadProblem.UNREACHABLE)

        assertEquals(SurfaceContent.Stale(none, NOW, ReadProblem.UNREACHABLE), reading.contentAt(NOW))
    }

    @Test
    fun `a value from the future is stale, because its age is unknown`() {
        val future = NOW + minute + minute

        assertEquals(SurfaceContent.Stale(none, future, problem = null), readAt(none, future).contentAt(NOW))
    }

    @Test
    fun `without a value there is a reason and never a zero`() {
        assertEquals(
            SurfaceContent.Missing(SurfaceContent.Reason.WAITING),
            (null as Reading<AlertCounts>?).contentAt(NOW),
        )
        ReadProblem.entries.forEach { problem ->
            assertEquals(
                SurfaceContent.Missing(SurfaceContent.Reason.valueOf(problem.name)),
                Reading<AlertCounts>(problem = problem).contentAt(NOW),
            )
        }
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
        assertEquals(ReadProblem.FAILED, StackError.Server(status = 502, message = "db-1 is down").toProblem())
    }
}

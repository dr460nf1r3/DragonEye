package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingLines
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingRuns
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock

/** The lines around a line of `dev/stack/loki-lines.json`. */
class SurroundingRunsStackTest {
    private val source = ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads())
    private val runs = SurroundingRuns(source, Clock.systemUTC())

    /** Two lines have the same time, and the filter and the parser find only one of them. */
    @Test
    fun `a line of a filtered query has all lines of its stream around it`() =
        runTest {
            val all = linesOf("""{job="missing"}""")
            val filtered = """{job="missing"} |= "attempt=2" | logfmt | line_format "{{.attempt}}""""
            val opened = linesOf(filtered).single()

            runs.open(backgroundScope, TestStack.profile, LinePlace("loki", opened))
            val shown = checkNotNull(runs.result.first { it.lines != null || it.problem != null }.lines)

            val stream = all.filter { it.stream == opened.stream }.map { it.text }
            assertEquals(stream.sorted(), shown.lines.map { it.line.text }.sorted())
            assertEquals(opened.time, shown.openLine()?.time)
        }

    private fun SurroundingLines.openLine(): LogLine? = lines.find { it.key == openKey }?.line

    private suspend fun linesOf(expression: String): List<LogLine> =
        source
            .lines(TestStack.profile, LogQuery(source = "loki", expression = expression, range = stackPeriod()))
            .single()
            .expectSuccess()
            .lines
}

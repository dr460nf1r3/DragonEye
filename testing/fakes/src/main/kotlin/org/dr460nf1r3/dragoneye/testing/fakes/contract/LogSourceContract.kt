package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SECOND = 1_000_000_000L
private const val APP = "app"
private const val WORKER = "worker"

/** What the fake and Loki must have in common. Loki adds labels to a stream, so a test asks only for its own ones. */
abstract class LogSourceContract {
    protected abstract val server: LogServer
    private val run by lazy { LogRun(server) }

    @Test
    fun `the newest line is the first one, with nanoseconds`() =
        runTest {
            run.store("a" to 1, "c" to SECOND + 1, "b" to 2)

            val lines = run.lines().page().lines

            assertEquals(listOf("c" to SECOND + 1, "b" to 2L, "a" to 1L), lines.map { it.text to run.placeOf(it) })
        }

    @Test
    fun `the start is in the range, and the end is not`() =
        runTest {
            run.store("before" to 1, "start" to 2, "end" to 3)

            assertEquals(listOf("start"), run.lines(run.range(from = 2, until = 3)).texts())
        }

    @Test
    fun `the limit keeps the newest lines and says if there can be older ones`() =
        runTest {
            run.store("a" to 1, "b" to 2, "c" to 3)

            assertEquals(listOf("c", "b"), run.lines(limit = 2).texts())
            assertEquals(listOf(false, true), listOf(2, 4).map { run.lines(limit = it).page().isLast })
        }

    @Test
    fun `the server can permit fewer lines than the query asks for`() =
        runTest {
            run.store("a" to 1)

            val limits = listOf(1, server.maximum + 1).map { run.lines(limit = it).page().limit }

            assertEquals(listOf(1, server.maximum), limits)
        }

    @Test
    fun `lines with the same time stay, also from two streams`() =
        runTest {
            run.store("a" to 1, "b" to 1)
            run.store("a" to 1, app = WORKER)

            assertEquals(listOf("a", "a", "b"), run.lines().texts().sorted())
        }

    @Test
    fun `each collection asks again`() =
        runTest {
            run.store("a" to 1)
            val lines = run.lines()
            lines.page()

            run.store("b" to 2)

            assertEquals(listOf("b", "a"), lines.texts())
        }

    @Test
    fun `a line has the labels of its stream`() =
        runTest {
            run.store("a" to 1, app = WORKER)

            val labels =
                run
                    .lines()
                    .page()
                    .lines
                    .single()
                    .stream
                    .labels

            assertEquals(WORKER, labels[APP])
        }

    @Test
    fun `the labels are in the order of the alphabet`() =
        runTest {
            run.store("a" to 1, app = WORKER)
            run.store("b" to 2)

            val names = run.labelNames()

            assertEquals(names.sorted().distinct(), names)
            assertEquals(setOf(APP, "run"), names.toSet().intersect(setOf(APP, "run")))
            assertEquals(listOf("api", WORKER), run.labelValues(APP))
        }

    @Test
    fun `an unknown label has no values`() =
        runTest {
            run.store("a" to 1)

            assertEquals(emptyList<String>(), run.labelValues("unknown"))
        }

    private suspend fun Flow<Outcome<LogPage>>.page(): LogPage = single().expectSuccess()

    private suspend fun Flow<Outcome<LogPage>>.texts(): List<String> = page().lines.map { it.text }
}

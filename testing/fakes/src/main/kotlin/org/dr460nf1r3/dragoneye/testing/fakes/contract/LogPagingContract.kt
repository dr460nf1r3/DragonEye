package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The paging of `core:logs` with the pages of a real server, or with the ones of the fake. */
abstract class LogPagingContract {
    protected abstract val server: LogServer
    private val run by lazy { LogRun(server) }

    @Test
    fun `each line comes one time, also when lines have the same time`() =
        runTest {
            run.store("a" to 1, "b" to 2, "c" to 2, "d" to 2, "e" to 3)
            run.store("b" to 2, "f" to 2, app = "worker")

            for (limit in 1..4) {
                val paging = run.allPages(limit)

                assertEquals(listOf(3L, 2L, 2L, 2L, 2L, 2L, 1L), paging.lines.map(run::placeOf))
                assertEquals(listOf("a", "b", "b", "c", "d", "e", "f"), paging.texts().sorted())
                assertFalse("With $limit lines", paging.hasGap)
            }
        }

    @Test
    fun `the lines before a time with too many lines still come`() =
        runTest {
            run.store("old" to 1, "new" to 3)
            run.store(*Array(server.maximum + 1) { "$it" to 2L })

            val paging = run.allPages(limit = server.maximum)

            val texts = paging.texts()
            assertTrue(paging.hasGap)
            assertEquals(listOf("new", "old"), listOf(texts.first(), texts.last()))
            assertEquals(server.maximum + 2, texts.size)
            assertEquals(texts.distinct(), texts)
        }

    private fun LogPaging.texts(): List<String> = lines.map { it.text }
}

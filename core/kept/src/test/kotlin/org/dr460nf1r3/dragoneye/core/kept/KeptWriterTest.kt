package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class KeptWriterTest {
    private val store = FakeKeptStore()

    @Test
    fun `writes the first value at once and then the last one of each minute`() =
        runTest {
            val writer = writer()
            repeat(20) { round ->
                writer.save(SAMPLE_PROFILE, keptText("round $round"))
                runCurrent()
                advanceTimeBy(5.seconds)
            }
            assertEquals("round 12", kept())
            assertEquals(2, store.writes.size)

            advanceTimeBy(60.seconds)
            assertEquals("round 19", kept())
            assertEquals(3, store.writes.size)
        }

    @Test
    fun `a value after a pause is written at once`() =
        runTest {
            val writer = writer()
            writer.save(SAMPLE_PROFILE, keptText("first"))
            advanceTimeBy(61.seconds)
            writer.save(SAMPLE_PROFILE, keptText("second"))
            runCurrent()

            assertEquals("second", kept())
        }

    @Test
    fun `each entry has its own minute`() =
        runTest {
            val writer = writer()
            writer.save(SAMPLE_PROFILE, keptText("one", id = "a"))
            writer.save(SAMPLE_PROFILE, keptText("two", id = "b"))
            runCurrent()

            assertEquals(listOf("a", "b"), store.writes)
        }

    @Test
    fun `a flush writes what waits, and only one time`() =
        runTest {
            val writer = writerWithWaiting(this, "second")
            writer.flush()
            assertEquals("second", kept())

            advanceTimeBy(300.seconds)
            assertEquals(2, store.writes.size)
        }

    /** The same user can sign in again before the turn of the write. */
    @Test
    fun `each end of the profile drops what waits, and nothing of another profile`() =
        runTest {
            val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
            ProfileEnd.entries.forEach { end ->
                val writer = writer()
                listOf(SAMPLE_PROFILE, work).forEach { writer.save(it, keptText("first")) }
                runCurrent()
                listOf(SAMPLE_PROFILE, work).forEach { writer.save(it, keptText("late")) }
                writer.forget(SAMPLE_PROFILE.id, end)
                store.deleteAll(SAMPLE_PROFILE.id)
                advanceTimeBy(300.seconds)

                assertEquals("$end", null, kept())
                assertEquals("late", store.read(work, KEPT_TEXT, "a")?.value)
            }
        }

    @Test
    fun `a change also has the value that still waits, and keeps its time`() =
        runTest {
            val writer = writerWithWaiting(this, "second")
            writer.change(SAMPLE_PROFILE, KEPT_TEXT, "a") { "$it, changed" }
            advanceTimeBy(61.seconds)

            assertEquals(Dated("second, changed", KEPT_AT), store.read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
        }

    @Test
    fun `a value can depend on the one in the store, and nothing keeps that one`() =
        runTest {
            val writer = writerWithWaiting(this, "second")
            writer.save(SAMPLE_PROFILE, KEPT_TEXT, "a") { null }
            advanceTimeBy(61.seconds)
            assertEquals("second", kept())

            writer.save(SAMPLE_PROFILE, KEPT_TEXT, "a") { last -> last?.run { keptText("$value and third") } }
            advanceTimeBy(61.seconds)
            assertEquals("second and third", kept())
        }

    @Test
    fun `a change of nothing makes no entry`() =
        runTest {
            writer().change(SAMPLE_PROFILE, KEPT_TEXT, "a") { "$it, changed" }
            runCurrent()

            assertEquals(null, kept())
        }

    @Test
    fun `a deletion does not wait, and wins over a value that waits`() =
        runTest {
            val writer = writerWithWaiting(this, "late")
            writer.delete(SAMPLE_PROFILE, KEPT_TEXT, "a")
            runCurrent()
            assertEquals(null, kept())

            advanceTimeBy(61.seconds)
            assertEquals(null, kept())
        }

    @Test
    fun `keeps only the entries that a list names`() =
        runTest {
            listOf("a", "b", "c").forEach { store.write(SAMPLE_PROFILE, keptText(it, id = it)) }
            val list = KeptKind(name = "list", version = 1, serializer = serializer<String>())
            store.write(SAMPLE_PROFILE, keptText("b", id = "all", kind = list))
            writer().retain(profile = SAMPLE_PROFILE, kind = KEPT_TEXT, list = list, listId = "all") { setOf(it) }
            runCurrent()

            assertEquals(listOf("b"), store.headers(SAMPLE_PROFILE, KEPT_TEXT).map { it.id })
        }

    /** The end of the session before can reach the writer later than the login. */
    @Test
    fun `what waits is not for the next user`() =
        runTest {
            var user = "dragon"
            val store = FakeKeptStore { user }
            val writer = KeptWriter(store, backgroundScope)
            repeat(2) { writer.save(SAMPLE_PROFILE, keptText("round $it")) }

            user = "other"
            writer.flush()

            assertNull(store.read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
        }

    @Test
    fun `a clear deletes what is there and what waits`() =
        runTest {
            val writer = writerWithWaiting(this, "late")
            writer.clear()
            advanceTimeBy(300.seconds)

            assertEquals(null to 0L, kept() to store.size())
        }

    // The first value is written at once, and the next one waits for its turn.
    private suspend fun writerWithWaiting(
        test: TestScope,
        text: String,
    ): KeptWriter {
        val writer = test.writer()
        writer.save(SAMPLE_PROFILE, keptText("first"))
        test.runCurrent()
        writer.save(SAMPLE_PROFILE, keptText(text))
        return writer
    }

    private fun TestScope.writer() = KeptWriter(store, backgroundScope)

    private suspend fun kept() = store.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value
}

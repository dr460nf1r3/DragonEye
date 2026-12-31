package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/** What each store does that keeps the work of the user of a profile. A fake thus cannot differ from the files. */
abstract class OwnedStoreContract {
    protected val home = ProfileId("home")
    protected val work = ProfileId("work")

    /** The texts by which the tests know the entries. */
    protected abstract fun entries(profile: ProfileId): Flow<List<String>>

    protected abstract suspend fun add(
        profile: ProfileId,
        entry: String,
    ): Outcome<Unit>

    /** The next write fails. */
    protected abstract fun breakWrites()

    protected abstract fun repairWrites()

    @Test
    fun `each profile has its own entries, and none at first`() =
        runTest {
            assertEquals(emptyList<String>(), entries(home).first())

            add(home, "up")
            add(work, "down")

            assertEquals(listOf("up"), entries(home).first())
            assertEquals(listOf("down"), entries(work).first())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a screen sees each change`() =
        runTest {
            val seen = mutableListOf<Int>()
            backgroundScope.launch { entries(home).collect { seen += it.size } }
            testScheduler.runCurrent()
            add(home, "up")
            entries(home).first { it.isNotEmpty() }
            testScheduler.runCurrent()

            assertEquals(listOf(0, 1), seen)
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            val written = setOf("up", "node_load1")
            written.map { entry -> launch { add(home, entry) } }.joinAll()

            assertEquals(written, entries(home).first().toSet())
        }

    @Test
    fun `a write that fails is an answer, and the next one works`() =
        runTest {
            add(home, "up")
            breakWrites()

            assertEquals(Outcome.Failure(StackError.StorageFailed), add(home, "down"))
            assertEquals(listOf("up"), entries(home).first())

            repairWrites()
            assertEquals(Outcome.Success(Unit), add(home, "down"))
            assertEquals(setOf("down", "up"), entries(home).first().toSet())
        }
}

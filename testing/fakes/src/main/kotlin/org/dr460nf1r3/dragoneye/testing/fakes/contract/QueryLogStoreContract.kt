package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** What each [QueryLogStore] does. A subclass runs these tests on its store, so a fake cannot differ from the files. */
abstract class QueryLogStoreContract {
    protected val home = ProfileId("home")
    protected val work = ProfileId("work")
    protected abstract val store: QueryLogStore

    /** The next write fails. */
    protected abstract fun breakWrites()

    protected abstract fun repairWrites()

    @Test
    fun `each profile has its own log, which is empty at first`() =
        runTest {
            assertEquals(QueryLog(), store.log(home).first())

            run(home, "up")
            store.update(home) { it.withSaved("Up", ConsoleQuery("up")) }
            run(work, "down")

            assertEquals(listOf("up"), expressions(home))
            assertEquals(listOf("Up"), log(home).saved.map { it.name })
            assertEquals(listOf("down"), expressions(work))
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a screen sees each change`() =
        runTest {
            val seen = mutableListOf<Int>()
            backgroundScope.launch { store.log(home).collect { seen += it.past.size } }
            testScheduler.runCurrent()
            run(work, "down")
            run(home, "up")
            store.log(home).first { it.past.isNotEmpty() }
            testScheduler.runCurrent()

            assertEquals(listOf(0, 1), seen)
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            val written = setOf("up", "node_load1")
            written.map { expression -> launch { run(home, expression) } }.joinAll()

            assertEquals(written, expressions(home).toSet())
        }

    @Test
    fun `a write that fails is an answer, and the next one works`() =
        runTest {
            run(home, "up")
            breakWrites()

            assertEquals(Outcome.Failure(StackError.StorageFailed), run(home, "down"))
            breakWrites()
            assertEquals(Outcome.Failure(StackError.StorageFailed), store.delete(home))
            assertEquals(listOf("up"), expressions(home))

            repairWrites()
            assertEquals(Outcome.Success(Unit), run(home, "down"))
            assertEquals(listOf("down", "up"), expressions(home))
        }

    @Test
    fun `the end of a session takes the history of its profile and leaves the saved queries`() =
        runTest {
            store.fill(listOf(home, work))

            store.forgetHistory(home)

            assertEquals(emptyList<String>(), expressions(home))
            assertEquals(listOf("Up"), log(home).saved.map { it.name })
            assertEquals(listOf("up"), expressions(work))
        }

    @Test
    fun `deletes all queries of one profile only`() =
        runTest {
            store.fill(listOf(home, work))

            store.delete(home)

            assertEquals(QueryLog(), log(home))
            assertEquals(listOf("Up"), log(work).saved.map { it.name })
        }

    protected suspend fun run(
        profile: ProfileId,
        expression: String,
    ): Outcome<Unit> = store.update(profile) { it.withRun(ConsoleQuery(expression), Instant.EPOCH) }

    protected suspend fun expressions(profile: ProfileId): List<String> = log(profile).past.map { it.expression }

    protected suspend fun log(profile: ProfileId): QueryLog = store.log(profile).first()
}

private suspend fun QueryLogStore.fill(profiles: List<ProfileId>) =
    profiles.forEach { profile ->
        update(profile) { it.withRun(ConsoleQuery("up"), Instant.EPOCH).withSaved("Up", ConsoleQuery("up")) }
    }

package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

private val HOME = ProfileId("home")
private val SIGN_OUT = PendingEnd(HOME, ProfileEnd.SIGNED_OUT)
private val DONE = Outcome.Success(Unit)
private val FAILED = Outcome.Failure(StackError.StorageFailed)

class AllProfileDataTest {
    private val steps = mutableListOf<String>()
    private val broken = mutableSetOf("second")
    private val pending =
        object : PendingEnds {
            private val state = MutableStateFlow(emptySet<PendingEnd>())
            override val ends: Flow<Set<PendingEnd>> = state

            override suspend fun add(end: PendingEnd) {
                steps += "note"
                state.update { it + end }
            }

            override suspend fun remove(end: PendingEnd) = state.update { it - end }
        }
    private val stores =
        listOf("first", "second", "third").map { name ->
            object : ProfileData {
                override suspend fun forget(
                    profile: ProfileId,
                    end: ProfileEnd,
                ): Outcome<Unit> {
                    steps += name
                    if (name in broken && name == "first") throw IOException(name)
                    return if (name in broken) FAILED else DONE
                }
            }
        }

    private fun start() = AllProfileData({ pending }) { stores.toSet() }

    private fun AllProfileData.signOut(result: Outcome<Unit> = DONE) =
        runBlocking { end(HOME, ProfileEnd.SIGNED_OUT) { result.also { steps += "login" } } }

    private fun AllProfileData.isLeft() = runBlocking { dataLeft.first() }

    private fun left() = runBlocking { pending.ends.first() }

    @Test
    fun `the session ends before any store can fail, and each store is asked`() {
        broken += "first"
        val data = start()

        assertEquals(DONE, data.signOut())

        assertEquals(listOf("note", "login", "first", "second", "third"), steps)
        assertEquals(setOf(SIGN_OUT) to true, left() to data.isLeft())
    }

    /** The other stores can have data of the next user already. */
    @Test
    fun `a repetition asks only the stores that failed, until they work`() {
        val data = start()
        data.signOut()
        steps.clear()

        runBlocking { data.repeat() }
        assertEquals(listOf("second") to setOf(SIGN_OUT), steps to left())

        broken.clear()
        runBlocking { repeat(2) { data.repeat() } }
        assertEquals(listOf("second", "second") to emptySet<Any>(), steps to left())
        assertEquals(false, data.isLeft())
    }

    /** The app can be killed at each step, and the next process only has the note. */
    @Test
    fun `the next process deletes what this one could not`() {
        broken.clear()
        assertThrows(IOException::class.java) {
            runBlocking { start().end<Unit>(HOME, ProfileEnd.SIGNED_OUT) { throw IOException("The process ended") } }
        }
        assertEquals(setOf(SIGN_OUT), left())
        steps.clear()

        runBlocking { start().repeat() }

        assertEquals(listOf("first", "second", "third") to emptySet<Any>(), steps to left())
    }

    @Test
    fun `a login that cannot go for lack of storage gets a second chance after the deletion`() {
        broken.clear()
        var isFull = true
        val result =
            runBlocking {
                start().end(HOME, ProfileEnd.SIGNED_OUT) {
                    steps += "login"
                    if (isFull) FAILED.also { isFull = false } else DONE
                }
            }

        assertEquals(DONE, result)
        assertEquals(listOf("note", "login", "first", "second", "third", "login"), steps)
        assertEquals(FAILED, start().signOut(FAILED))
    }

    /** The profile still has its old address, so its data is not old. */
    @Test
    fun `a new address that the phone cannot save deletes nothing`() {
        broken.clear()
        val move = PendingEnd(HOME, ProfileEnd.MOVED)

        assertEquals(FAILED, runBlocking { start().end(HOME, ProfileEnd.MOVED) { FAILED } })
        assertEquals(listOf("note") to emptySet<Any>(), steps to left())

        runBlocking { pending.add(move) }
        runBlocking { start().end(HOME, ProfileEnd.MOVED) { FAILED } }
        assertEquals("an earlier move still has to delete its data", setOf(move), left())
    }

    @Test
    fun `a user who leaves the screen does not stop the deletion`() {
        broken.clear()
        runBlocking {
            val screen =
                launch {
                    start().end(HOME, ProfileEnd.SIGNED_OUT) { DONE.also { yield() } }
                    awaitCancellation()
                }
            yield()
            screen.cancelAndJoin()
        }

        assertEquals(listOf("note", "first", "second", "third") to emptySet<Any>(), steps to left())
    }
}

package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

private val OLD = SAMPLE_PROFILE.copy(name = "Old")
private val DONE = Outcome.Success(Unit)
private val FULL = Outcome.Failure(StackError.StorageFailed)

class RestoreTest {
    private val source = filledPhone()

    private fun target() =
        MemoryPhone(listOf(OLD)).apply {
            sessions[OLD.id] = "old-token"
            queries[OLD.id] = "old_query"
        }

    @Test
    fun `another phone has the same state after a restore`() =
        runTest {
            val target = target()

            assertEquals(DONE, target.backups().restore(target.backupOf(source)))
            assertEquals(source.visible(), target.visible())
            assertEquals(emptySet<Any>(), target.leftovers() + target.pending.ends.first())
            assertEquals(null, target.journal)
        }

    @Test
    fun `an empty phone gets all of the backup`() =
        runTest {
            val target = MemoryPhone()

            assertEquals(DONE, target.backups().restore(target.backupOf(source)))
            assertEquals(source.visible(), target.visible())
        }

    @Test
    fun `a backup without a profile leaves none`() =
        runTest {
            val target = target()

            assertEquals(DONE, target.backups().restore(target.backupOf(MemoryPhone())))
            assertEquals(MemoryPhone().visible(), target.visible())
            assertEquals(emptySet<Any>(), target.leftovers())
        }

    /** The same IDs would let the deletion of the old profiles take the new ones with it. */
    @Test
    fun `the same phone can restore its own backup, also two times`() =
        runTest {
            val before = source.visible()
            val backup = source.backupOf(source)

            repeat(2) { assertEquals(DONE, source.backups().restore(backup)) }

            assertEquals(before, source.visible())
            assertEquals(emptySet<Any>(), source.leftovers())
        }

    @Test
    fun `the phone leaves the relays while the old tokens are there`() =
        runTest {
            val target = target()

            target.backups().restore(target.backupOf(source))

            assertEquals(listOf<Any>(OLD.id to "old-token"), target.left)
            assertEquals(0, target.renewals)
        }

    @Test
    fun `a user who leaves the screen does not stop the restore in the middle`() =
        runTest {
            val target = target()
            val backup = target.backupOf(source)
            lateinit var screen: Job
            target.onLeave = {
                screen.cancel()
                yield()
            }

            screen = launch { target.backups().restore(backup) }
            screen.join()

            assertEquals(source.visible(), target.visible())
            assertEquals(null, target.journal)
        }

    /** The journal, three contents of a profile, two settings and the list come before the restore is valid. */
    @Test
    fun `a failure at each write leaves the old state or the new one`() =
        runTest {
            val results =
                eachWrite { target, number ->
                    target.fault = Fault.Fails(number)
                    target
                        .backups()
                        .restore(target.backupOf(source))
                        .also { target.assertCompleteInNextProcess(it == DONE) }
                }

            assertEquals(List(7) { FULL }, results.takeWhile { it != DONE })
            assertEquals(setOf(DONE), results.drop(7).toSet())
        }

    @Test
    fun `a full storage leaves the old state or the new one as soon as it has space again`() =
        runTest {
            eachWrite { target, number ->
                target.fault = Fault.Full(number)
                val result = target.backups().restore(target.backupOf(source))
                target.fault = Fault.None
                target.assertCompleteInNextProcess(result == DONE)
            }
        }

    @Test
    fun `the end of the process at each write leaves the old state or the new one`() =
        runTest {
            listOf(false, true).forEach { isWritten ->
                val results =
                    eachWrite { target, number ->
                        target.fault = Fault.Ends(number, isWritten)
                        target.assertEndsInRestore()
                        target.fault = Fault.None
                        (target.mark != null).also { target.assertCompleteInNextProcess(it) }
                    }

                assertEquals(List(if (isWritten) 6 else 7) { false }, results.takeWhile { !it })
            }
        }

    /** The repetition of the deletion is not a reason to write old settings over the choice of the user. */
    @Test
    fun `a choice of the user after a restore that failed stays`() =
        runTest {
            val target = target()
            val backup = target.backupOf(source)
            target.fault = Fault.Fails(4)
            assertEquals(FULL, target.backups().restore(backup))
            target.settings["appearance"] = "chosen"

            assertEquals(DONE, target.backups().recover())
            assertEquals("chosen", target.settings["appearance"])
        }

    @Test
    fun `a restore that failed registers the phone at its relays again`() =
        runTest {
            val target = target()
            val backup = target.backupOf(source)
            target.fault = Fault.Fails(7)

            assertEquals(FULL, target.backups().restore(backup))
            assertEquals(listOf(OLD.id) to 1, target.left.map { it.first } to target.renewals)
        }

    /** The user can delete all restored profiles, and the storage can be full all the time. */
    @Test
    fun `a restore that was valid is never taken back`() =
        runTest {
            val target = target()
            target.fault = Fault.Ends(at = 8, isWritten = false)
            target.assertEndsInRestore()
            assertNotNull(target.journal)
            target.fault = Fault.None
            target.list = ProfileList(emptyList(), active = null)

            assertEquals(DONE, target.backups().recover())
            assertEquals(source.settings, target.settings)
        }

    @Test
    fun `a damaged journal does not stop the start`() =
        runTest {
            val target = target().apply { journal = """{"mark":7,"old":["secret-id"]""" }

            assertEquals(DONE, target.backups().recover())
            assertEquals(listOf("The journal of a restore cannot be read"), target.logger.lines)
        }

    private suspend fun <T> eachWrite(runOnNewPhone: suspend (MemoryPhone, Int) -> T): List<T> {
        val counted = target()
        counted.backups().restore(counted.backupOf(source)).expectSuccess()
        return (1..counted.writes).map { runOnNewPhone(target(), it) }
    }

    private suspend fun MemoryPhone.assertEndsInRestore() {
        val backup = backupOf(source)
        val result =
            try {
                backups().restore(backup)
            } catch (_: ProcessEnded) {
                null
            }
        assertEquals("the process did not end", null, result)
    }

    private suspend fun MemoryPhone.assertCompleteInNextProcess(isNew: Boolean) {
        val expected = if (isNew) source.visible() else target().visible()
        backups().recover().expectSuccess()
        data().repeat()
        assertEquals(expected, visible())
        assertEquals(emptySet<Any>(), leftovers() + pending.ends.first())
        backups().recover().expectSuccess()
        assertEquals(null, journal)
    }
}

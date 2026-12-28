package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What each [ProfileStore] does. A subclass runs these tests on its store, so a fake cannot differ from the files. */
abstract class ProfileStoreContract {
    protected val home = profile("home")
    protected val work = profile("work")
    protected abstract val store: ProfileStore

    /** The next write fails. */
    protected abstract fun breakWrites()

    @Test
    fun `the first profile becomes the active one`() =
        runTest {
            assertNull(store.active.first())

            store.save(home)
            store.save(work)

            assertEquals(home, store.active.first())
        }

    @Test
    fun `replaces a profile with the same ID`() =
        runTest {
            store.save(home)
            store.save(home.copy(name = "Renamed"))

            assertEquals(listOf("Renamed"), store.profiles.first().map { it.name })
        }

    @Test
    fun `changes only the profile with the ID`() =
        runTest {
            store.save(home)
            store.save(work)

            val changed = store.update(work.id) { it.copy(name = it.name + " 2") }

            assertEquals(Outcome.Success(work.copy(name = "work 2")), changed)
            assertEquals(listOf(home, work.copy(name = "work 2")), store.profiles.first())
            assertEquals(home, store.active.first())
        }

    @Test
    fun `a change does not bring a deleted profile back`() =
        runTest {
            store.save(home)

            assertEquals(Outcome.Success(null), store.update(work.id) { it })
            assertEquals(listOf(home), store.profiles.first())
        }

    @Test
    fun `ignores a profile that does not exist`() =
        runTest {
            store.save(home)

            store.activate(work.id)

            assertEquals(home, store.active.first())
        }

    @Test
    fun `makes another profile active when the active one is deleted`() =
        runTest {
            store.save(home)
            store.save(work)

            store.delete(home.id)
            assertEquals(work, store.active.first())

            store.delete(work.id)
            assertNull(store.active.first())
        }

    @Test
    fun `a write that fails is an answer and changes nothing`() =
        runTest {
            store.save(home)
            val writes =
                listOf<suspend ProfileStore.() -> Outcome<Any?>>(
                    { save(work) },
                    { update(home.id) { it.copy(name = it.name + " 2") } },
                    { delete(home.id) },
                )

            writes.forEach { write ->
                breakWrites()
                assertEquals(Outcome.Failure(StackError.StorageFailed), store.write())
            }
            assertEquals(listOf(home), store.profiles.first())
        }

    private fun profile(name: String): Profile = SAMPLE_PROFILE.copy(id = ProfileId(name), name = name)
}

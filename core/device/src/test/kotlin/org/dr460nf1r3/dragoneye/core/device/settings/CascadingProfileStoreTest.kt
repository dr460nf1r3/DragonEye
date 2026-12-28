package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class CascadingProfileStoreTest {
    /** A widget can save an answer of the old Grafana until the profile has the new one. */
    @Test
    fun `another Grafana deletes the data before and after the profile changes`() =
        runTest {
            val other = SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")

            assertEquals(listOf(SAMPLE_PROFILE, other), profilesWhenForgotten { save(other) })
            assertEquals(listOf(SAMPLE_PROFILE, other), profilesWhenForgotten { update(other.id) { other } })
        }

    @Test
    fun `another name keeps the data`() =
        runTest {
            val renamed = SAMPLE_PROFILE.copy(name = "Renamed")

            assertEquals(emptyList<Profile>(), profilesWhenForgotten { save(renamed) })
            assertEquals(emptyList<Profile>(), profilesWhenForgotten { update(renamed.id) { renamed } })
        }

    /** A registration can save its answer between the first deletion and the end of the profile. */
    @Test
    fun `a delete takes the data before and after the profile goes`() =
        runTest {
            val saved = FakeProfileStore(SAMPLE_PROFILE)
            val left = mutableListOf<Int>()
            val count: Deletion = { Outcome.Success(Unit).also { left += saved.profiles.first().size } }

            CascadingProfileStore(saved, ofGrafana = listOf(count), ofProfile = listOf(count)).delete(SAMPLE_PROFILE.id)

            assertEquals(listOf(1, 1, 0, 0), left)
        }

    @Test
    fun `a store that fails does not keep the data of the other ones, and the user can try again`() =
        runTest {
            val saved = FakeProfileStore(SAMPLE_PROFILE)
            val moved = SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")
            val failure = Outcome.Failure(StackError.StorageFailed)
            var answer: Outcome<Unit> = failure
            var deletions = 0
            val last: Deletion = { Outcome.Success(Unit).also { deletions++ } }
            val profiles = CascadingProfileStore(saved, ofGrafana = listOf({ answer }, last), ofProfile = listOf(last))

            assertEquals(failure, profiles.delete(SAMPLE_PROFILE.id))
            assertEquals(2, deletions)
            assertEquals(failure, profiles.save(moved))
            assertEquals(failure, profiles.update(moved.id) { moved })
            assertEquals(4, deletions)
            assertEquals(listOf(SAMPLE_PROFILE), saved.profiles.first())

            answer = Outcome.Success(Unit)
            assertEquals(answer, profiles.delete(SAMPLE_PROFILE.id))
            assertEquals(emptyList<Profile>(), saved.profiles.first())
        }

    /** The form would say that nothing is saved, and its next try would find no other Grafana. */
    @Test
    fun `data that stays after the write does not make the write a failure`() =
        runTest {
            val saved = FakeProfileStore(SAMPLE_PROFILE)
            val moved = SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")
            var calls = 0
            val failsAfterWrite: Deletion = {
                if (++calls % 2 == 0) Outcome.Failure(StackError.StorageFailed) else Outcome.Success(Unit)
            }
            val profiles = CascadingProfileStore(saved, ofGrafana = listOf(failsAfterWrite))

            assertEquals(Outcome.Success(moved), profiles.update(moved.id) { moved })
            assertEquals(Outcome.Success(Unit), profiles.save(SAMPLE_PROFILE))
            assertEquals(Outcome.Success(Unit), profiles.delete(SAMPLE_PROFILE.id))
            assertEquals(emptyList<Profile>() to 6, saved.profiles.first() to calls)
        }

    private suspend fun profilesWhenForgotten(write: suspend ProfileStore.() -> Unit): List<Profile> {
        val saved = FakeProfileStore(SAMPLE_PROFILE)
        val seen = mutableListOf<Profile>()
        CascadingProfileStore(
            saved,
            ofGrafana = listOf { Outcome.Success(Unit).also { seen += saved.profiles.first() } },
        ).write()
        return seen
    }
}

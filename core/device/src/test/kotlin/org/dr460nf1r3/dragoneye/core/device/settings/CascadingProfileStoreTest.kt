package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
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
            val count: suspend (ProfileId) -> Unit = { left += saved.profiles.first().size }

            CascadingProfileStore(saved, contents = emptySet(), forgetGrafana = count, count).delete(SAMPLE_PROFILE.id)

            assertEquals(listOf(1, 1, 0, 0), left)
        }

    private suspend fun profilesWhenForgotten(write: suspend ProfileStore.() -> Unit): List<Profile> {
        val saved = FakeProfileStore(SAMPLE_PROFILE)
        val seen = mutableListOf<Profile>()
        val seenByWatch = mutableListOf<Profile>()
        val watch = KeptContent { _, _ -> seenByWatch += saved.profiles.first() }
        CascadingProfileStore(saved, setOf(watch), forgetGrafana = { seen += saved.profiles.first() }).write()
        assertEquals("the watch forgets at the same time", seen, seenByWatch)
        return seen
    }
}

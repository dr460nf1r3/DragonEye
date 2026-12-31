package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.has
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.ownAll
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Test

/** What a screen of all profiles knows about one of them never goes to another user of this one. */
class GuardedProfilesTest {
    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, work)
    private val settings = FakeAlertListSettings(hasAll = true)
    private val sessions = FakeSessions().apply { startSession(work.id, "dragon") }

    @Test
    fun `another user or another Grafana ends only its profile, and for good`() {
        val events: List<suspend () -> Unit> =
            listOf(
                { profiles.save(work.copy(grafanaUrl = "https://other.example.org")) },
                { sessions.startSession(work.id, "kim") },
            )
        events.forEach { event ->
            runTest {
                profiles.save(work)
                sessions.startSession(work.id, "dragon")
                val own = profiles.ownAll(sessions, settings)
                assertEquals(listOf(SAMPLE_PROFILE, work), own.together.first())

                event()
                assertEquals(listOf(SAMPLE_PROFILE), own.together.first())
                assertEquals(false, own.has(work.id))

                profiles.save(work)
                sessions.startSession(work.id, "dragon")
                assertEquals("the screen is closed by now", listOf(SAMPLE_PROFILE), own.together.first())
            }
        }
    }

    @Test
    fun `another active profile and the end of a session change nothing`() =
        runTest {
            val own = profiles.ownAll(sessions, settings)

            profiles.activate(work.id)
            sessions.signOut(work.id)

            assertEquals(listOf(SAMPLE_PROFILE, work), own.together.first())
        }

    @Test
    fun `it belongs to the users of its start, also before somebody reads it`() =
        runTest {
            val own = profiles.ownAll(sessions, settings)
            sessions.startSession(work.id, "kim")

            assertEquals(listOf(SAMPLE_PROFILE), own.together.first())
        }

    @Test
    fun `there is nothing to show together without the choice, or with one profile`() =
        runTest {
            val own = profiles.ownAll(sessions, settings)

            settings.hasAllProfiles.value = false
            assertEquals(null, own.together.first())

            settings.hasAllProfiles.value = true
            profiles.delete(work.id)
            assertEquals(null, own.together.first())
        }
}

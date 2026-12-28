package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Test

/** What a screen started with never goes to another user or another company. */
@OptIn(ExperimentalCoroutinesApi::class)
class GuardedProfileTest {
    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, work)
    private val sessions = FakeSessions().apply { startSession(SAMPLE_PROFILE.id, "dragon") }
    private val own = profiles.own(sessions)

    @Test
    fun `another profile, another Grafana and another user end it for good`() {
        val events: List<suspend () -> Unit> =
            listOf(
                { profiles.activate(work.id) },
                { profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")) },
                { sessions.startSession(SAMPLE_PROFILE.id, "kim") },
                { profiles.delete(SAMPLE_PROFILE.id) },
            )
        events.forEach { event ->
            runTest {
                profiles.save(SAMPLE_PROFILE)
                profiles.activate(SAMPLE_PROFILE.id)
                sessions.startSession(SAMPLE_PROFILE.id, "dragon")
                val own = profiles.own(sessions)
                assertEquals(SAMPLE_PROFILE, own.current())

                event()
                assertEquals(null, own.current())

                profiles.save(SAMPLE_PROFILE)
                profiles.activate(SAMPLE_PROFILE.id)
                sessions.startSession(SAMPLE_PROFILE.id, "dragon")
                assertEquals("the screens are closed by now", null, own.current())
            }
        }
    }

    /** The first write of a screen can be its first look at the profile. */
    @Test
    fun `it belongs to the owner of its start, also before somebody reads it`() =
        runTest {
            profiles.activate(work.id)

            assertEquals(null, own.current())
        }

    @Test
    fun `the same user can sign in again, but no other one`() =
        runTest {
            val seen = mutableListOf<Profile?>()
            backgroundScope.launch { own.profile.toList(seen) }
            runCurrent()

            sessions.signOut(SAMPLE_PROFILE.id)
            sessions.startSession(SAMPLE_PROFILE.id, "dragon")
            runCurrent()
            assertEquals("a login loads nothing by itself", listOf<Profile?>(SAMPLE_PROFILE), seen)

            sessions.signOut(SAMPLE_PROFILE.id)
            assertEquals(SAMPLE_PROFILE, own.current())
            sessions.startSession(SAMPLE_PROFILE.id, "kim")
            runCurrent()
            assertEquals(listOf(SAMPLE_PROFILE, null), seen)
        }

    @Test
    fun `it follows a new name or a new data source of the profile`() =
        runTest {
            assertEquals(SAMPLE_PROFILE, own.current())
            val changed = SAMPLE_PROFILE.copy(name = "House", lokiUid = "loki")

            profiles.save(changed)

            assertEquals(changed, own.current())
        }

    @Test
    fun `without a profile it waits for the first one and its login`() =
        runTest {
            val profiles = FakeProfileStore()
            val sessions = FakeSessions()
            val own = profiles.own(sessions)
            assertEquals(null, own.current())

            profiles.save(SAMPLE_PROFILE)
            assertEquals(SAMPLE_PROFILE, own.current())
            sessions.startSession(SAMPLE_PROFILE.id, "dragon")

            assertEquals(SAMPLE_PROFILE, own.current())
        }
}

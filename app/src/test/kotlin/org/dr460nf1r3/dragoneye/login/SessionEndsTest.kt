package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

private val SIGNED_IN = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = null, email = null))

@OptIn(ExperimentalCoroutinesApi::class)
class SessionEndsTest {
    private val home = SAMPLE_PROFILE
    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(home, work)
    private val sessions = FakeSessions()
    private var isFull = false
    private val data = FakeProfileData { if (isFull) throw IOException("The storage is full") }
    private val ends =
        SessionEnds(
            profiles = profiles,
            sessions = sessions,
            data = AllProfileData { setOf(data) },
            logger = FakeLogger(),
        )

    @Test
    fun `tells the end of a session, also one that ended in an earlier process`() =
        runTest(UnconfinedTestDispatcher()) {
            sessions.setState(home.id, SIGNED_IN)
            ends.follow(backgroundScope)
            assertEquals(listOf(work.id to ProfileEnd.SESSION_ENDED), data.ends)

            sessions.setState(home.id, SessionState.SignedOut)

            assertEquals(listOf(work.id, home.id).map { it to ProfileEnd.SESSION_ENDED }, data.ends)
        }

    @Test
    fun `a full storage does not stop the next end`() =
        runTest(UnconfinedTestDispatcher()) {
            sessions.setState(home.id, SIGNED_IN)
            isFull = true
            ends.follow(backgroundScope)

            isFull = false
            sessions.setState(home.id, SessionState.SignedOut)

            assertEquals(listOf(home.id to ProfileEnd.SESSION_ENDED), data.ends)
        }
}

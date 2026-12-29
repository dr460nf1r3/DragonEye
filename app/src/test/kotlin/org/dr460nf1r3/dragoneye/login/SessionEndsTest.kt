package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

private val SIGNED_IN = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = null, email = null))

@OptIn(ExperimentalCoroutinesApi::class)
class SessionEndsTest {
    private val home = SAMPLE_PROFILE
    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(home, work)
    private val sessions = FakeSessions()
    private val pending = FakePendingEnds()
    private val data = FakeProfileData()
    private val ends =
        SessionEnds(
            profiles = profiles,
            sessions = sessions,
            data = profileDataOf(pending) { setOf(data) },
            pending = pending,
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

    /** The app can miss the short time without a session between two logins. */
    @Test
    fun `another user ends the session of the user before, and the same user does not`() =
        runTest(UnconfinedTestDispatcher()) {
            profiles.delete(work.id)
            sessions.setState(home.id, SIGNED_IN)
            ends.follow(backgroundScope)

            sessions.setState(home.id, SessionState.SignedIn(SIGNED_IN.user.copy(displayName = "Dragon")))
            assertEquals(emptyList<Any>(), data.ends)

            sessions.setState(home.id, signedInAs("other"))
            assertEquals(listOf(home.id to ProfileEnd.SESSION_ENDED), data.ends)
        }

    /** The Android Keystore is busy for a moment. */
    @Test
    fun `a login that the phone cannot read is no end`() =
        runTest(UnconfinedTestDispatcher()) {
            listOf(home, work).forEach { sessions.setState(it.id, SIGNED_IN) }
            sessions.setState(work.id, SessionState.Unreadable)
            ends.follow(backgroundScope)

            listOf(SessionState.Unreadable, SIGNED_IN).forEach { sessions.setState(home.id, it) }

            assertEquals(emptyList<Any>(), data.ends)
        }

    /** An earlier process could not complete the sign-out of the user before. */
    @Test
    fun `a deletion that is pending at the start is repeated each minute until it works`() =
        runTest(UnconfinedTestDispatcher()) {
            listOf(home, work).forEach { sessions.setState(it.id, SIGNED_IN) }
            val end = PendingEnd(home.id, ProfileEnd.SIGNED_OUT)
            pending.add(end)
            data.isFailing = true
            ends.follow(backgroundScope)
            advanceTimeBy(130.seconds)
            assertEquals(List(3) { end.profile to end.end }, data.ends)

            data.isFailing = false
            advanceTimeBy(300.seconds)

            assertEquals(4 to emptySet<PendingEnd>(), data.ends.size to pending.ends.first())
        }
}

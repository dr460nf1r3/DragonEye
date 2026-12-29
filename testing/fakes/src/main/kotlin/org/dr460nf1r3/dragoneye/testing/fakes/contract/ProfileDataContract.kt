package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Test

private val MOVED = SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")

/** What each [ProfileData] does. An architecture test looks for a subclass for each one. */
abstract class ProfileDataContract(
    /** The ends after which nobody can write for the owner before. A subclass says why it leaves one out. */
    private val ends: Set<ProfileEnd> = ProfileEnd.entries.toSet(),
) {
    protected val sessions = FakeSessions()
    protected val profiles = FakeProfileStore(SAMPLE_PROFILE)
    protected val owners: ProfileOwners = FakeProfileOwners(sessions, profiles)

    protected abstract val data: ProfileData

    /** Writes what an answer for the [profile] brings. */
    protected abstract suspend fun write(profile: Profile)

    /** True if the current owner of the [profile] can see something of an answer. */
    protected abstract suspend fun hasData(profile: Profile): Boolean

    /** The answer to a request can come after the end and after the deletion. */
    @Test
    fun `the next owner sees nothing, also of an answer that comes after the end`() {
        ends.forEach { end ->
            runTest {
                profiles.save(SAMPLE_PROFILE)
                sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
                write(SAMPLE_PROFILE)
                val hasAnswer = hasData(SAMPLE_PROFILE)

                perform(end)
                assertEquals(Outcome.Success(Unit), data.forget(SAMPLE_PROFILE.id, end))
                write(SAMPLE_PROFILE)

                assertEquals("$end", true to false, hasAnswer to hasData(nextAfter(end)))
            }
        }
    }

    private suspend fun perform(end: ProfileEnd) {
        when (end) {
            ProfileEnd.DELETED -> profiles.delete(SAMPLE_PROFILE.id)
            ProfileEnd.MOVED -> profiles.save(MOVED)
            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> endSession()
        }
    }

    private fun endSession() = sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)

    // With OIDC the user stays at another address.
    private suspend fun nextAfter(end: ProfileEnd): Profile {
        if (end == ProfileEnd.MOVED) return MOVED
        profiles.save(SAMPLE_PROFILE)
        sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))
        return SAMPLE_PROFILE
    }
}

package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.junit.Assert.assertEquals
import org.junit.Test

private val HOME = ProfileId("home")
private val TOLD = HOME to ProfileEnd.SIGNED_OUT

class SessionsWithProfileDataTest {
    private val login =
        FakeSessions().apply {
            setState(HOME, SessionState.SignedIn(UserIdentity(login = "dragon", displayName = null, email = null)))
        }
    private val states = mutableListOf<Boolean>()
    private val data =
        FakeProfileData {
            currentCoroutineContext().ensureActive()
            states += login.state(HOME).first() is SessionState.SignedIn
        }

    /** An open dashboard can save its last answer as long as the login exists. */
    @Test
    fun `a sign-out deletes the data before and after the login goes`() =
        runTest {
            SessionsWithProfileData(login, AllProfileData { setOf(data) }).signOut(HOME)

            assertEquals(listOf(true, false), states)
            assertEquals(listOf(TOLD, TOLD), data.ends)
        }

    @Test
    fun `a user who leaves the screen while a server does not answer leaves no data`() =
        runTest {
            val waits = CompletableDeferred<Unit>()
            val slow =
                object : Sessions by login {
                    override suspend fun signOut(profile: ProfileId) {
                        login.signOut(profile)
                        waits.complete(Unit)
                        awaitCancellation()
                    }
                }
            val screen = launch { SessionsWithProfileData(slow, AllProfileData { setOf(data) }).signOut(HOME) }
            waits.await()

            screen.cancelAndJoin()

            assertEquals(listOf(true, false), states)
        }
}

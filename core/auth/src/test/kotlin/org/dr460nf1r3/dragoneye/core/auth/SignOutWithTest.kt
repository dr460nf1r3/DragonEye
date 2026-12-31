package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.REVOCATION_PATH
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val NOT_WRITTEN = Outcome.Failure(StackError.StorageFailed)

/** A change of the profile that its login does not survive. */
class SignOutWithTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val storage = FakeSealedStorage()
    private val app by lazy { TestApp(stack, storage = storage) }
    private val profile: ProfileId get() = stack.profile.id
    private val moved get() = stack.profile.copy(grafanaUrl = "${stack.base}/moved")

    private fun revocations() = stack.requestsTo(REVOCATION_PATH).size

    @Test
    fun `a change that fails keeps the login here and at the server`() =
        runTest {
            app.signIn()

            val result = app.recordedSessions().signOutWith<Unit>(profile) { NOT_WRITTEN }

            assertEquals(NOT_WRITTEN to 0, result to revocations())
            assertTrue(app.restarted().get() is Outcome.Success)
        }

    @Test
    fun `the login ends here and at the server after the change`() =
        runTest {
            app.signIn()
            val during = mutableListOf<SessionState>()

            val result =
                app.recordedSessions().signOutWith(profile) {
                    during += app.state()
                    Outcome.Success("changed")
                }

            assertEquals(Outcome.Success("changed"), result)
            assertTrue("$during", during.single() is SessionState.SignedIn)
            assertEquals(SessionState.SignedOut to 1, app.state() to revocations())
        }

    /** A screen can ask the new Grafana as soon as the profile has its address. The old login must not go there. */
    @Test
    fun `a request between the change and the sign-out gets no login, and the server still ends it`() =
        runTest {
            app.signIn()

            app.recordedSessions().signOutWith(profile) {
                assertEquals(Outcome.Failure(StackError.SignedOut), app.get(profile = moved))
                Outcome.Success(Unit)
            }

            assertEquals(emptyList<Any>(), stack.requests.filter { "moved" in it.url.encodedPath })
            assertEquals(1, revocations())
        }

    @Test
    fun `the change counts although the phone cannot delete the login yet`() =
        runTest {
            app.signIn()
            storage.isWritable = false

            assertEquals(Outcome.Success(Unit), app.recordedSessions().signOutWith(profile) { Outcome.Success(Unit) })

            assertEquals(SessionState.SignedOut, app.restarted().state())
        }

    @Test
    fun `the process can end after the change, and the login still goes to no other server`() =
        runTest {
            app.signIn()
            val next = app.restarted()

            assertEquals(Outcome.Failure(StackError.SignedOut), next.get(profile = moved))

            assertEquals(emptyList<Any>(), stack.requests.filter { "moved" in it.url.encodedPath })
            assertEquals(SessionState.SignedOut, next.state())
        }
}

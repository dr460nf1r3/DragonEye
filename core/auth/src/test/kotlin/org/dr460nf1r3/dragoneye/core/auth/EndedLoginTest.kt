package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

private val NOT_WRITTEN = Outcome.Failure(StackError.StorageFailed)
private val SIGNED_OUT = Outcome.Failure(StackError.SignedOut)

/** A phone without free storage or with a busy Android Keystore. */
class EndedLoginTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val storage = FakeSealedStorage()
    private val app by lazy { TestApp(stack, storage = storage) }

    private fun TestApp.data() = profileDataOf(pending) { setOf(loginData) }

    private suspend fun TestApp.signOut(): Outcome<Unit> =
        sessionsWith { profile, removal -> data().end(profile, ProfileEnd.SIGNED_OUT, removal) }
            .signOut(stack.profile.id)

    @Test
    fun `a sign-out that cannot be written ends the session, also for the next process`() =
        runTest {
            app.signIn()
            storage.isWritable = false

            assertEquals(NOT_WRITTEN, app.signOut())

            assertEquals(1, stack.requestsTo(SimulatedStack.REVOCATION_PATH).size)
            listOf(app, app.restarted()).forEach { process ->
                assertEquals(SessionState.SignedOut to SIGNED_OUT, process.state() to process.get())
            }
        }

    @Test
    fun `the next process deletes the login as soon as it can`() =
        runTest {
            app.signIn()
            storage.isWritable = false
            app.signOut()
            val next = app.restarted()
            assertTrue("refresh-secret" in next.savedText())

            storage.isWritable = true
            next.data().repeat()

            assertFalse("refresh-secret" in next.savedText())
            assertEquals(emptySet<Any>(), next.pending.ends.first() + next.pending.profiles.first())
        }

    @Test
    fun `the repetition of a sign-out does not delete the login that came after it`() =
        runTest {
            app.signIn()
            storage.isWritable = false
            app.signOut()
            storage.isWritable = true
            app.signIn()

            app.data().repeat()

            assertTrue(app.restarted().state() is SessionState.SignedIn)
        }

    @Test
    fun `a login that nobody could read at the sign-out does not come back`() =
        runTest {
            app.signIn()
            storage.isReadable = false

            assertEquals(NOT_WRITTEN, app.signOut())
            storage.isReadable = true

            assertEquals(SessionState.SignedOut, app.state())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a fault that ends is no sign-out`() =
        runTest {
            val signedIn = app.signIn().state()
            storage.isReadable = false
            val states = mutableListOf<SessionState>()
            backgroundScope.launch { app.sessions.state(stack.profile.id).toList(states) }
            advanceTimeBy(5.minutes)
            assertEquals(listOf<SessionState>(SessionState.Unreadable), states)

            storage.isReadable = true
            advanceTimeBy(2.minutes)

            assertEquals(listOf(SessionState.Unreadable, signedIn), states)
        }

    /** The caller deletes data after a refusal, and the refusal can be for the user before. */
    @Test
    fun `an answer is for nobody while the phone cannot read who is signed in`() =
        runTest {
            app.signIn()
            stack.override = {
                storage.isReadable = false
                MockResponse(code = 403)
            }

            assertEquals(NOT_WRITTEN, app.get())
        }
}

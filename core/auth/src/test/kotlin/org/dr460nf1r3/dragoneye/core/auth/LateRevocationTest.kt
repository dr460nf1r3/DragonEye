package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.REVOCATION_PATH
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.formOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val FIRST_LOGIN = "refresh-secret-2"

/** The user signs out while the Android Keystore is busy, so the app does not know what to end at the server. */
class LateRevocationTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val storage = FakeSealedStorage()
    private val app by lazy { TestApp(stack, storage = storage) }

    private suspend fun signOutUnreadable() {
        app.signIn()
        assertTrue(FIRST_LOGIN in app.savedText())
        storage.isReadable = false
        assertEquals(Outcome.Failure(StackError.StorageFailed), app.recordedSessions().signOut(stack.profile.id))
        storage.isReadable = true
    }

    private suspend fun TestApp.revoked(): List<String?> {
        awaitLateWork()
        return stack.requestsTo(REVOCATION_PATH).map { formOf(it)["token"] }
    }

    @Test
    fun `the later deletion also ends the login at the server, in the next process too`() =
        runTest {
            signOutUnreadable()
            assertEquals(emptyList<String>(), app.revoked())
            val next = app.restarted()

            repeat(2) { next.data().repeat() }

            assertFalse("refresh-secret" in next.savedText())
            assertEquals(listOf(FIRST_LOGIN), next.revoked())
        }

    @Test
    fun `a server that does not answer does not keep the login on the phone`() =
        runTest {
            signOutUnreadable()
            stack.override = { request ->
                val stall = MockResponse.Builder().onResponseStart(SocketEffect.Stall).build()
                stall.takeIf { request.url.encodedPath == REVOCATION_PATH }
            }

            app.data().repeat()

            assertFalse("refresh-secret" in app.savedText())
            assertEquals(emptySet<Any>(), app.pending.ends.first() + app.pending.profiles.first())
        }

    @Test
    fun `the next login replaces the old one, which ends at the server`() =
        runTest {
            signOutUnreadable()

            app.signIn()

            assertEquals(listOf(FIRST_LOGIN), app.revoked())
            assertTrue(app.get() is Outcome.Success)
        }

    @Test
    fun `a keystore that is back during the sign-out lets the server end the login at once`() =
        runTest {
            app.signIn()
            storage.isReadable = false
            val sessions =
                app.sessionsWith { profile, removal ->
                    app.data().end(profile, ProfileEnd.SIGNED_OUT) {
                        storage.isReadable = true
                        removal()
                    }
                }

            assertEquals(Outcome.Success(Unit), sessions.signOut(stack.profile.id))

            assertEquals(listOf(FIRST_LOGIN), app.revoked())
        }

    /** The backup that replaces the profile can have the same login, and the phone uses it after the restore. */
    @Test
    fun `a profile that a restore replaces does not end its login at the server`() =
        runTest {
            app.signIn()

            app.data().end(stack.profile.id, ProfileEnd.DELETED) { Outcome.Success(Unit) }

            assertFalse("refresh-secret" in app.savedText())
            assertEquals(emptyList<String>(), app.revoked())
        }
}

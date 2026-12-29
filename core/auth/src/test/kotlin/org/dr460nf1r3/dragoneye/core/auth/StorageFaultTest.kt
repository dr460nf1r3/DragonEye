package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The [BrokenStorage] must not crash the app. */
class StorageFaultTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack, storage = BrokenStorage) }

    @Test
    fun `gives a typed error when the login cannot be saved`() =
        runTest {
            val outcome = app.sessions.beginLogin(stack.profile)

            assertEquals(Outcome.Failure(StackError.StorageFailed), outcome)
        }

    @Test
    fun `does not know who is signed in while the session cannot be read`() =
        runTest {
            assertEquals(SessionState.Unreadable, app.state())
            assertEquals(Outcome.Failure(StackError.StorageFailed), app.get())
            assertEquals(Outcome.Failure(StackError.StorageFailed), app.sessions.signOut(stack.profile.id))
        }
}

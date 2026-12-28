package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Other operators see this name at each silence, so each login method must give one. */
class UserNameTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }

    @Test
    fun `each login method gives the name of the user`() =
        runTest {
            app.signIn()
            assertEquals(Outcome.Success("Dragon Admin"), app.sessions.userName(stack.profile.id))

            stack.grafanaUsers += "Bearer glsa_1" to """{"login":"sa-1-phone","name":"phone","email":"sa-1-phone"}"""
            app.sessions.signInWithToken(stack.profile.copy(login = LoginMethod.ServiceAccount), "glsa_1")
            assertEquals(Outcome.Success("phone"), app.sessions.userName(stack.profile.id))

            stack.grafanaUsers += "Basic YTpi" to """{"login":"a","name":""}"""
            app.sessions.signIn(stack.profile.copy(login = LoginMethod.Password), userName = "a", password = "b")
            assertEquals(Outcome.Success("a"), app.sessions.userName(stack.profile.id))
        }

    @Test
    fun `a blank name is not a name`() {
        val user = UserIdentity(login = "dragon", displayName = " ", email = null)

        assertEquals("dragon", user.shownName)
    }

    @Test
    fun `a profile without a login has no name`() =
        runTest {
            assertEquals(Outcome.Failure(StackError.SignedOut), app.sessions.userName(stack.profile.id))
        }
}

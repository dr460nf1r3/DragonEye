package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A user copies the token of a service account from a web page. */
class PastedTokenTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val profile by lazy { stack.profile.copy(login = LoginMethod.ServiceAccount) }

    @Test
    fun `accepts a token with space around it`() =
        runTest {
            stack.grafanaUsers["Bearer glsa_abc"] = """{"login":"sa-1-phone"}"""

            assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, " glsa_abc\n"))
        }

    @Test
    fun `refuses a text that cannot be a token without a crash`() =
        runTest {
            listOf("", " ", "glsa_a\nb", "glsa_ä", "glsa a").forEach { text ->
                assertEquals(text, LoginResult.WrongCredentials, app.sessions.signInWithToken(profile, text))
            }

            assertEquals(emptyList<Any>(), stack.requests)
        }
}

package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StackDirectLoginTest {
    private val withPassword = StackDevice(profile = TestStack.profile.copy(login = LoginMethod.Password))
    private val withToken = StackDevice(profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount))
    private val newDashboard = RequestContent.Json("""{"dashboard": {"title": "Not permitted"}}""")

    @Test
    fun `signs in with a password and calls Grafana with the role of the user`() =
        runTest {
            assertEquals(LoginResult.SignedIn, withPassword.signInAsLocal(TestStack.LOCAL_PASSWORD))

            val user = UserIdentity(login = "local", displayName = "Local Editor", email = "local@dragoneye.test")
            assertEquals(SessionState.SignedIn(user), withPassword.state())
            assertEquals("local", withPassword.readUser().login())
            val organizations = withPassword.send(ApiRequest(Method.GET, "/api/user/orgs")).json().jsonArray
            assertEquals(listOf("Editor"), organizations.map { it.role() })
        }

    @Test
    fun `refuses a wrong password and a wrong token`() =
        runTest {
            assertEquals(LoginResult.WrongCredentials, withPassword.signInAsLocal("dragon"))
            assertEquals(LoginResult.WrongCredentials, withPassword.signInAsLocal(""))
            assertEquals(LoginResult.WrongCredentials, withToken.signInWithToken("${TestStack.serviceToken}0"))

            assertEquals(SessionState.SignedOut, withPassword.state())
            assertEquals(SessionState.SignedOut, withToken.state())
        }

    @Test
    fun `signs in with the token of a service account and cannot write as a Viewer`() =
        runTest {
            assertEquals(LoginResult.SignedIn, withToken.signInWithToken(TestStack.serviceToken))

            val user = (withToken.state() as SessionState.SignedIn).user
            assertEquals("dragoneye-viewer", user.displayName)
            assertEquals(user.login, withToken.readUser().login())
            withToken.send(ApiRequest(Method.GET, "/api/dashboards/uid/dragoneye-node")).json()
            val write = withToken.send(ApiRequest(Method.POST, "/api/dashboards/db", body = newDashboard))
            assertTrue("$write", (write as? Outcome.Failure)?.error is StackError.Forbidden)
        }

    @Test
    fun `sign-out ends the session on the device only`() =
        runTest {
            withToken.signInWithToken(TestStack.serviceToken)

            withToken.sessions.signOut(withToken.profile.id)

            assertEquals(Outcome.Failure(StackError.SignedOut), withToken.readUser())
            assertEquals(LoginResult.SignedIn, withToken.signInWithToken(TestStack.serviceToken))
        }

    private fun JsonElement.role(): String {
        val role = jsonObject.getValue("role")
        return role.jsonPrimitive.content
    }

    private suspend fun StackDevice.signInAsLocal(password: String): LoginResult =
        sessions.signIn(profile, TestStack.LOCAL_USER, password)

    private suspend fun StackDevice.signInWithToken(token: String): LoginResult =
        sessions.signInWithToken(profile, token)
}

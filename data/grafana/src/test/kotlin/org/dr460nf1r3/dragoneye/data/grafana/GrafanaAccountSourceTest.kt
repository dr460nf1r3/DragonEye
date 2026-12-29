package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class GrafanaAccountSourceTest {
    private val answers =
        mutableMapOf<String, Outcome<ApiResponse>>(
            "/api/user" to answer("""{"id": 7, "login": "viewer", "email": "viewer@example.org", "orgId": 2}"""),
            "/api/org" to answer("""{"id": 2, "name": "Operations"}"""),
            "/api/frontend/settings" to answer("""{"namespace": "org-2"}"""),
        )
    private val http = FakeAuthenticatedHttp { answers[it.path] ?: Outcome.Failure(StackError.NotFound) }
    private val accounts = GrafanaAccountSource(http, ParserThreads())
    private val expected =
        Account(
            userId = "7",
            login = "viewer",
            email = "viewer@example.org",
            organizationId = "2",
            organization = "Operations",
            namespace = "org-2",
        )

    @Test
    fun `reads the user and the organization`() =
        runTest {
            assertEquals(expected, accounts.account(SAMPLE_PROFILE).value())
        }

    @Test
    fun `an older server has no namespace`() =
        runTest {
            answers["/api/frontend/settings"] = answer("{}")

            assertEquals(expected.copy(namespace = null), accounts.account(SAMPLE_PROFILE).value())
        }

    @Test
    fun `gives the error of a request that fails`() =
        runTest {
            answers["/api/org"] = Outcome.Failure(StackError.Unreachable)

            assertEquals(Outcome.Failure(StackError.Unreachable), accounts.account(SAMPLE_PROFILE))
        }
}

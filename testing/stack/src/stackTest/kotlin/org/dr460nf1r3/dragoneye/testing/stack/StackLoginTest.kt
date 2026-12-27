package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

class StackLoginTest {
    @Test
    fun `each user has the Grafana role of the group in Authelia`() =
        runTest {
            val roles = StackUser.entries.associateWith { StackHttp(it).readRole() }

            val expected =
                mapOf(StackUser.DRAGON to "Admin", StackUser.EDITOR to "Editor", StackUser.VIEWER to "Viewer")
            assertEquals(expected, roles)
        }

    @Test
    fun `the token reads the health and a dashboard`() =
        runTest {
            val http = StackHttp(StackUser.VIEWER)

            val health = http.read("/api/health").jsonObject
            val dashboard = http.read("/api/dashboards/uid/dragoneye-node").jsonObject

            assertEquals("ok", health.getValue("database").jsonPrimitive.content)
            val content = dashboard.getValue("dashboard").jsonObject
            assertEquals("Node overview", content.getValue("title").jsonPrimitive.content)
        }

    @Test
    fun `an unknown dashboard is not found`() =
        runTest {
            val request = ApiRequest(ApiRequest.Method.GET, "/api/dashboards/uid/unknown")

            val answer = StackHttp(StackUser.VIEWER).send(TestStack.profile, request)

            assertEquals(Outcome.Failure(StackError.NotFound), answer)
        }

    private suspend fun StackHttp.readRole(): String {
        val organization = read("/api/user/orgs").jsonArray.single().jsonObject
        return organization.getValue("role").jsonPrimitive.content
    }

    private suspend fun StackHttp.read(path: String): JsonElement =
        when (val answer = send(TestStack.profile, ApiRequest(ApiRequest.Method.GET, path))) {
            is Outcome.Success<ApiResponse> -> Json.parseToJsonElement(answer.value.body)
            is Outcome.Failure -> throw AssertionError("GET $path gave ${answer.error}")
        }
}

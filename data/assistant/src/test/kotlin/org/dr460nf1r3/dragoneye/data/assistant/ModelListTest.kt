package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal class ModelListTest {
    @get:Rule
    val models = ModelServerRule()

    private fun listOf(
        answer: MockResponse,
        format: ApiFormat = ApiFormat.OPENAI_RESPONSES,
    ): ModelList {
        models.server.enqueue(answer)
        return runBlocking { models.client.models(models.connection(format).copy(model = "")) }
    }

    @Test
    fun `gives the names in the order of the server`() {
        val names = """{"id":"b","object":"model"},{"id":"a"},{"id":"b"},{"id":" "},{"name":"c"}"""
        val body = """{"object":"list","data":[$names]}"""

        ApiFormat.entries.forEach { format ->
            assertEquals(ModelList.Known(listOf("b", "a")), listOf(MockResponse(body = body), format))
            val request = models.server.takeRequest()
            assertEquals("GET /v1/models", "${request.method} ${request.target}")
            assertEquals(KEY, request.headers["x-api-key"] ?: request.headers["Authorization"]?.removePrefix("Bearer "))
        }
    }

    @Test
    fun `asks the official host for all models at once`() {
        val official = models.connection(ApiFormat.ANTHROPIC, "https://api.anthropic.com")

        assertEquals("https://api.anthropic.com/v1/models?limit=1000", "${Endpoint(official).models().url}")
    }

    /** The user can then type the name. */
    @Test
    fun `a server without a list gives the reason`() {
        val expected =
            mapOf(
                MockResponse(code = 404) to ModelFailure.NotFound(null),
                MockResponse(code = 401) to ModelFailure.KeyRefused,
                MockResponse(body = "<html>") to ModelFailure.Unreadable,
                MockResponse(body = "{}") to ModelFailure.Unreadable,
                MockResponse(code = 500, body = """{"error":"$KEY"}""") to ModelFailure.Server(500, "…"),
            )

        expected.forEach { (answer, failure) -> assertEquals(ModelList.Failed(failure), listOf(answer)) }
    }

    @Test
    fun `an address or a server that is not there gives the reason`() {
        val connection = models.connection(ApiFormat.ANTHROPIC)
        val wrongKey = runBlocking { models.client.models(connection.copy(key = ApiKey("ä"))) }
        models.server.close()
        val gone = runBlocking { models.client.models(connection) }

        assertEquals(ModelList.Failed(ModelFailure.KeyRefused), wrongKey)
        assertEquals(ModelList.Failed(ModelFailure.Unreachable), gone)
    }
}

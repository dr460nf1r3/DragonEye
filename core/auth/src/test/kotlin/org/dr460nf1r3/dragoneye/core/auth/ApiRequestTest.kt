package org.dr460nf1r3.dragoneye.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ApiRequestTest {
    @Test
    fun `refuses a path that can send the token to another host`() {
        listOf("https://evil.example", "//evil.example/api", ".evil.example/api", "@evil.example", "").forEach { path ->
            assertThrows("Accepted $path", IllegalArgumentException::class.java) {
                ApiRequest(ApiRequest.Method.GET, path)
            }
        }
    }

    @Test
    fun `refuses a header that belongs to the login or the connection`() {
        val credentials = listOf("Authorization", "authorization", "Proxy-Authorization", "Cookie")
        val connection =
            listOf("Host", "Content-Type", "Content-Length", "Transfer-Encoding", "Connection", "Accept-Encoding")
        (credentials + connection).forEach {
            assertThrows("Accepted $it", IllegalArgumentException::class.java) { withHeader(it, value = "x") }
        }
    }

    @Test
    fun `refuses a header that can add another one`() {
        listOf(
            "" to "x",
            "A B" to "x",
            "Authorization " to "x",
            "A\nAuthorization" to "x",
            "A" to "x\r\nCookie: y",
            "A" to "ä",
        ).forEach { (name, value) ->
            assertThrows("Accepted $name: $value", IllegalArgumentException::class.java) { withHeader(name, value) }
        }
    }

    private fun withHeader(
        name: String,
        value: String,
    ) = ApiRequest(ApiRequest.Method.GET, "/api", headers = mapOf(name to value))

    @Test
    fun `accepts a path on the server`() {
        assertEquals("/api/user", ApiRequest(ApiRequest.Method.GET, "/api/user").path)
    }
}

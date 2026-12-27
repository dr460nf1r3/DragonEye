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
    fun `accepts a path on the server`() {
        assertEquals("/api/user", ApiRequest(ApiRequest.Method.GET, "/api/user").path)
    }
}

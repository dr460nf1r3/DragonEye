package org.dr460nf1r3.dragoneye.core.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamNameTest {
    @Test
    fun `the name has the program and its host`() {
        assertEquals(
            StreamName(program = "nginx", host = "web-1"),
            nameOf("job" to "nginx", "host" to "web-1", "level" to "info"),
        )
        assertEquals(
            StreamName(program = "orders", host = "api-0"),
            nameOf("container" to "main", "app" to "orders", "pod" to "api-0"),
        )
    }

    @Test
    fun `a stream can have one of them or none`() {
        assertEquals(StreamName(program = "nginx", host = null), nameOf("job" to "nginx"))
        assertEquals(
            StreamName(program = null, host = "web-1"),
            nameOf("service_name" to "unknown_service", "instance" to "web-1"),
        )
        assertEquals(StreamName(program = null, host = null), nameOf("filename" to "/var/log/messages"))
    }

    private fun nameOf(vararg labels: Pair<String, String>) = LogStream(mapOf(*labels)).name
}

package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoggedErrorTest {
    private val lines = mutableListOf<String>()
    private val logger =
        object : Logger {
            override fun info(message: String) = Unit

            override fun warn(
                message: String,
                cause: Throwable?,
            ) {
                lines += message
            }
        }

    @Test
    fun `the log has the type and the place of an error, but not its message`() {
        logger.stopped("the query", IllegalStateException("password of the user"))

        val place = "An error stopped the query: IllegalStateException in LoggedErrorTest.kt:"
        assertTrue(lines.single(), lines.single().startsWith(place))
        assertFalse(lines.single(), "password" in lines.single())
    }

    @Test
    fun `an error without a place of the app still has a line`() {
        val error = IllegalStateException().apply { stackTrace = emptyArray() }

        logger.stopped("the query", error)

        assertEquals(listOf("An error stopped the query: IllegalStateException"), lines)
    }
}

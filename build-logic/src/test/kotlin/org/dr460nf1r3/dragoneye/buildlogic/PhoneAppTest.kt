package org.dr460nf1r3.dragoneye.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PhoneAppTest {
    private val script =
        """
        android {
            namespace = "org.example.code"
            defaultConfig {
                applicationId = "org.example.app"
                versionName = "1.2.3"
            }
        }
        """.trimIndent()

    @Test
    fun `reads what the watch app must have in common with the phone app`() {
        assertEquals(PhoneApp(applicationId = "org.example.app", versionName = "1.2.3"), phoneAppIn(script))
    }

    @Test
    fun `refuses a script in which a value has no line or two lines`() {
        listOf(script.replace("versionName", "version"), script.replace("namespace", "versionName")).forEach { text ->
            val failure = assertThrows(IllegalStateException::class.java) { phoneAppIn(text) }
            assertEquals("app/build.gradle.kts must have exactly one line versionName = \"...\"", failure.message)
        }
    }
}

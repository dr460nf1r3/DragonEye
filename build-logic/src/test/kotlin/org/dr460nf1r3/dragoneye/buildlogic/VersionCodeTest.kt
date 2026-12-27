package org.dr460nf1r3.dragoneye.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VersionCodeTest {
    @Test
    fun `gives each part of the version two digits`() {
        assertEquals(100, versionCodeOf("0.1.0"))
        assertEquals(10_203, versionCodeOf("1.2.3"))
        assertEquals(129_999, versionCodeOf("12.99.99"))
    }

    @Test
    fun `refuses a part that would run into the next one`() {
        listOf("1.100.0", "1.0.100").forEach { version ->
            assertThrows(IllegalArgumentException::class.java) { versionCodeOf(version) }
        }
    }

    @Test
    fun `refuses a name that release sh does not write`() {
        listOf("1.2", "1.2.3-beta", "v1.2.3", "").forEach { version ->
            assertThrows(IllegalArgumentException::class.java) { versionCodeOf(version) }
        }
    }
}

package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AlertKeyTest {
    @Test
    fun `the screens that an older version saved can open again`() {
        assertEquals(AlertKey("a1"), Json.decodeFromString<AlertKey>("""{"fingerprint":"a1"}"""))
    }

    @Test
    fun `the same alert of two profiles is two screens`() {
        val work = AlertKey("a1", profile = "work")

        assertEquals(work, Json.decodeFromString<AlertKey>(Json.encodeToString(work)))
        assertNotEquals(AlertKey("a1", profile = "home"), work)
    }
}

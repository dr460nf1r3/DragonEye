package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Test

class StackAlertTest {
    @Test
    fun `an alert fires until the test resolves it`() =
        runTest {
            val alert = StackAlert(mapOf("severity" to "critical"))

            alert.fire()
            eventually(StackAlert::firing) { alerts -> alerts.any { it["alertname"] == JsonPrimitive(alert.name) } }

            alert.resolve()
            eventually(StackAlert::firing) { alerts -> alerts.none { it["alertname"] == JsonPrimitive(alert.name) } }
        }
}

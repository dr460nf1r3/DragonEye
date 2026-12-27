package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshScopeTest {
    @Test
    fun `is the same after the work read it`() {
        val scopes =
            listOf(
                RefreshScope.Alerts(setOf(Fingerprint("a"), Fingerprint("b"))),
                RefreshScope.Alerts(emptySet()),
                RefreshScope.Everything(),
                RefreshScope.Everything(isAnnounced = true),
            )

        assertEquals(scopes, scopes.map { RefreshScope.parse(it.toJson()) })
    }

    @Test
    fun `a text that nobody can read hides no alert`() {
        assertEquals(RefreshScope.Everything(), RefreshScope.parse("{"))
        assertEquals(RefreshScope.Everything(), RefreshScope.parse("""{"type":"later"}"""))
    }

    /** WorkManager refuses input of more than 10240 bytes, and a group can have any number of alerts. */
    @Test
    fun `more alerts than the work can carry are all alerts`() {
        val alerts = List(PushMessage.MAX_ALERTS + 1) { Fingerprint("$it") }.toSet()

        assertEquals(RefreshScope.Everything(), RefreshScope.naming(alerts))
        assertEquals(RefreshScope.Alerts(alerts.drop(1).toSet()), RefreshScope.naming(alerts.drop(1).toSet()))
    }
}

package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `AlertFanOutTest` has the order of the deliveries. */
class OutboxTest {
    /** The app shows an alert that the message does not name only if the message is not complete. */
    @Test
    fun `one message for many alerts says that some are missing`() {
        val old = message(0..59)

        assertTrue(old.with(message(40..99)).isComplete)
        val tooMany = old.with(message(60..119))
        assertFalse(tooMany.isComplete)
        assertEquals(PushMessage.MAX_ALERTS, tooMany.firing.size)
        assertFalse("The missing ones stay missing", tooMany.with(message(0..0)).isComplete)
    }

    private fun message(prints: IntRange) =
        PushMessage(PHONE, firing = prints.map { Fingerprint("$it") }, resolved = emptyList())
}

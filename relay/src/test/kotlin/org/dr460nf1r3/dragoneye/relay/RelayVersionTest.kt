package org.dr460nf1r3.dragoneye.relay

import org.junit.Assert.assertTrue
import org.junit.Test

class RelayVersionTest {
    @Test
    fun `the build writes its version into the relay`() {
        assertTrue(relayVersion(), Regex("""\d+\.\d+\.\d+""").matches(relayVersion()))
    }
}

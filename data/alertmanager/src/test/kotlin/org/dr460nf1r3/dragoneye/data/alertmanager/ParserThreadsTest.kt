package org.dr460nf1r3.dragoneye.data.alertmanager

import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.junit.Test

/** An outage gives thousands of alerts in one answer. */
class ParserThreadsTest {
    @Test
    fun `no answer blocks the thread of the caller`() {
        assertParsedApart { http, threads ->
            val source = ProxyAlertSource(http, threads)
            source.alerts(PROFILE)
            source.groups(PROFILE)
        }
        assertParsedApart { http, threads -> ProxySilenceControl(http, threads).silences(PROFILE) }
    }
}

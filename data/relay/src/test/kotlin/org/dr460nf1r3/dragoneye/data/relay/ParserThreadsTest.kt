package org.dr460nf1r3.dragoneye.data.relay

import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.junit.Test
import java.time.Instant

class ParserThreadsTest {
    private val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")

    @Test
    fun `a page of the history does not block the thread of the caller`() {
        val query = HistoryQuery(TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(60)))

        assertParsedApart { http, threads ->
            RelayAlertHistory(FakeRelayHttp(http), threads).find(profile, query)
        }
    }
}

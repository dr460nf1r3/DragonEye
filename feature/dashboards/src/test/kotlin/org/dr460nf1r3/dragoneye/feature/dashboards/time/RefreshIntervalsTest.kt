package org.dr460nf1r3.dragoneye.feature.dashboards.time

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration

/**
 * The cases are ported from packages/grafana-ui/src/components/RefreshPicker/RefreshPicker.test.tsx of
 * Grafana 13.4.0 (Apache-2.0).
 */
class RefreshIntervalsTest {
    @Test
    fun `are the ones that Grafana has without a configuration`() {
        val upstream = listOf("5s", "10s", "30s", "1m", "5m", "15m", "30m", "1h", "2h", "1d")

        assertEquals(upstream.map(Duration::parse), REFRESH_INTERVALS)
    }
}

package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.junit.Test

class ParserThreadsTest {
    @Test
    fun `neither the dashboards nor the data sources block the thread of the caller`() {
        assertParsedApart { http, threads ->
            val catalog = GrafanaDashboardCatalog(http, threads)
            catalog.search(SAMPLE_PROFILE, text = "")
            catalog.dataSources(SAMPLE_PROFILE)
        }
        assertParsedApart { http, threads -> GrafanaDashboardCatalog(http, threads).load(SAMPLE_PROFILE, uid = "node") }
    }
}

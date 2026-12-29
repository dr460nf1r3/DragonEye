package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.junit.Test
import java.time.Instant

/** The answers for targets, rules and metric names have megabytes in a large stack. */
class ParserThreadsTest {
    private val range = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(60))
    private val source = SAMPLE_PROFILE.prometheusUid

    @Test
    fun `no list blocks the thread of the caller`() {
        assertParsedApart { http, threads -> ProxyTargetSource(http, threads).targets(SAMPLE_PROFILE) }
        assertParsedApart { http, threads -> ProxyRuleSource(http, threads).rules(SAMPLE_PROFILE) }
    }

    @Test
    fun `no name for a query blocks the thread of the caller`() {
        assertParsedApart { http, threads ->
            val catalog = ProxyPromqlCatalog(http, threads)
            catalog.metrics(SAMPLE_PROFILE, range, search = "up")
            catalog.metadata(SAMPLE_PROFILE)
        }
        assertParsedApart { http, threads ->
            val queries = ProxyLabelQueries(http, threads)
            queries.names(profile = SAMPLE_PROFILE, source = source, matches = emptyList(), range = range)
            queries.result(profile = SAMPLE_PROFILE, source = source, expression = "up", at = range.end)
        }
    }

    @Test
    fun `no part of the health blocks the thread of the caller`() {
        assertParsedApart { http, threads -> ProxyPrometheusHealth(http, threads).health(SAMPLE_PROFILE) }
        assertParsedApart { http, threads -> ProxyPrometheusHealth(http, threads).alertmanager(SAMPLE_PROFILE) }
    }
}

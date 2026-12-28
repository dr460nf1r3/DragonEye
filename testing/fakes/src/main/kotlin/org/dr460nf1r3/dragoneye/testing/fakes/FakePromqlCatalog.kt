package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog

/** Knows the names that the test puts in, and records each request in [requests]. */
class FakePromqlCatalog(
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : PromqlCatalog {
    val metrics = mutableMapOf<String, MetricMetadata>()

    /** The values of each label. */
    val labels = mutableMapOf<String, List<String>>()
    val requests = mutableListOf<String>()

    override suspend fun metrics(
        profile: Profile,
        range: TimeRange,
        search: String,
    ): Outcome<List<String>> {
        requests += "metrics($search)"
        return error.orElse { metrics.keys.filter { search in it } }
    }

    override suspend fun labelNames(
        profile: Profile,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>> {
        requests += "labelNames(${selector.orEmpty()})"
        return error.orElse { labels.keys.toList() }
    }

    override suspend fun labelValues(
        profile: Profile,
        range: TimeRange,
        label: String,
        selector: String?,
    ): Outcome<List<String>> {
        requests += "labelValues($label, ${selector.orEmpty()})"
        return error.orElse { labels[label].orEmpty() }
    }

    override suspend fun metadata(profile: Profile): Outcome<Map<String, MetricMetadata>> {
        requests += "metadata"
        return error.orElse { metrics.toMap() }
    }
}

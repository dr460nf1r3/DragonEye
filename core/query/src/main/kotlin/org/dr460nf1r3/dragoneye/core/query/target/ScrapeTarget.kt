package org.dr460nf1r3.dragoneye.core.query.target

import java.time.Instant
import kotlin.time.Duration

/** An address that Prometheus reads metrics from. */
public data class ScrapeTarget(
    /** The name of the scrape configuration, which is the job unless a rule changes the label. */
    val pool: String,
    val url: String,
    val labels: Map<String, String>,
    val health: Health,
    /** Null if the last scrape succeeded. */
    val lastError: String?,
    /** Null before the first scrape. */
    val lastScrape: Instant?,
    val scrapeDuration: Duration,
    val interval: String,
) {
    /** The state is [UNKNOWN] before the first scrape. */
    public enum class Health { UP, DOWN, UNKNOWN }
}

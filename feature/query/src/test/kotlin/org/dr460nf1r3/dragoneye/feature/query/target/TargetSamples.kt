package org.dr460nf1r3.dragoneye.feature.query.target

import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

/** The time at which Prometheus answers in the tests of the lists. */
internal val LISTED_AT: Instant = Instant.parse("2026-12-27T14:30:00Z")

internal fun listedBefore(seconds: Long): Instant = LISTED_AT - Duration.ofSeconds(seconds)

internal fun target(
    pool: String,
    host: String,
    error: String? = null,
): ScrapeTarget =
    ScrapeTarget(
        pool = pool,
        url = "http://$host/metrics",
        labels = mapOf("instance" to host, "job" to pool),
        health = if (error == null) Health.UP else Health.DOWN,
        lastError = error,
        lastScrape = listedBefore(seconds = 12),
        scrapeDuration = 5.4.milliseconds,
        interval = "15s",
    )

/** Prometheus found it and did not read it yet. */
internal fun newTarget(
    pool: String,
    host: String,
): ScrapeTarget = target(pool, host).copy(health = Health.UNKNOWN, lastScrape = null, scrapeDuration = 0.milliseconds)

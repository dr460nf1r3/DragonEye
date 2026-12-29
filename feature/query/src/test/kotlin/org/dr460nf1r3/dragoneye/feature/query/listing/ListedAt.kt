package org.dr460nf1r3.dragoneye.feature.query.listing

import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import java.time.Duration
import java.time.Instant

/** The time at which Prometheus answers in the tests of the lists. */
internal val LISTED_AT: Instant = MovedClock().now

internal fun listedBefore(seconds: Long): Instant = LISTED_AT - Duration.ofSeconds(seconds)

package org.dr460nf1r3.dragoneye.core.model

import java.time.Duration
import java.time.Instant

/**
 * How long a value is current. The refresh comes each 15 minutes and Android can delay it, so a value is stale when two
 * of them did not come.
 */
public val FRESH_FOR: Duration = Duration.ofMinutes(30)

// The clock of the phone can go back. A value from the future has an unknown age, so it is not current.
private val CLOCK_TOLERANCE: Duration = Duration.ofMinutes(1)

public fun Instant.isFreshAt(
    now: Instant,
    limit: Duration = FRESH_FOR,
): Boolean = isAfter(now - limit) && !isAfter(now + CLOCK_TOLERANCE)

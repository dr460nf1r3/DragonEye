package org.dr460nf1r3.dragoneye.core.model

import java.time.Duration
import java.time.Instant

/**
 * How long a value is current after a successful attempt. The surfaces read each 15 minutes and Android can delay it,
 * so a value is stale when two of these reads did not come.
 */
public val FRESH_FOR: Duration = Duration.ofMinutes(30)

// The clock of the phone can go back. A value from the future has an unknown age, so it is not current.
private val CLOCK_TOLERANCE: Duration = Duration.ofMinutes(1)

/** The one rule for the age of a value. A failure of the newest attempt makes a value stale at any age. */
public fun Instant.isFreshAt(
    now: Instant,
    limit: Duration = FRESH_FOR,
): Boolean = isAfter(now - limit) && hasKnownAgeAt(now)

/** False if the clock went back, so an age such as "2 minutes ago" would be wrong. */
public fun Instant.hasKnownAgeAt(now: Instant): Boolean = !isAfter(now + CLOCK_TOLERANCE)

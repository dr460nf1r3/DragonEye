package org.dr460nf1r3.dragoneye.core.kept

import java.time.Duration

/** The least time between two runs. WorkManager does not repeat work more often than each 15 minutes. */
public enum class RefreshInterval(
    public val length: Duration,
) {
    QUARTER_HOUR(Duration.parse("PT15M")),
    HALF_HOUR(Duration.parse("PT30M")),
    HOUR(Duration.ofHours(1)),
    TWO_HOURS(Duration.ofHours(2)),
    SIX_HOURS(Duration.parse("PT6H")),
    HALF_DAY(Duration.parse("PT12H")),
    DAY(Duration.ofDays(1)),
}

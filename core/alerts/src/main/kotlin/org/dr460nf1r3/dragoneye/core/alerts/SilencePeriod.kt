package org.dr460nf1r3.dragoneye.core.alerts

import java.time.Duration

/** The durations that the app offers in one step. */
public enum class SilencePeriod(
    public val duration: Duration,
) {
    ONE_HOUR(Duration.parse("PT1H")),
    FOUR_HOURS(Duration.parse("PT4H")),
    ONE_DAY(Duration.parse("P1D")),
}

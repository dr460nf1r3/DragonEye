package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

/** What the user can do with a silence from its notification. */
public enum class SilenceAction(
    /** Null ends the silence. */
    internal val extension: SilencePeriod?,
) {
    EXTEND_ONE_HOUR(SilencePeriod.ONE_HOUR),
    EXTEND_FOUR_HOURS(SilencePeriod.FOUR_HOURS),
    EXPIRE(extension = null),
}

package org.dr460nf1r3.dragoneye.core.logs.run

import org.dr460nf1r3.dragoneye.core.logs.TailEnd

/** The live tail of the list of [LogRuns]. */
public data class LiveState(
    val phase: Phase = Phase.OFF,
    /** The new lines per second. Null before the first second is over. */
    val rate: Double? = null,
    /** The number of new lines that the list does not show yet, because the user reads another place of it. */
    val waiting: Int = 0,
    /** Why the last tail ended without the user. */
    val end: TailEnd? = null,
) {
    val isOn: Boolean
        get() = phase != Phase.OFF

    public enum class Phase { OFF, CONNECTING, NO_NETWORK, OPEN }
}

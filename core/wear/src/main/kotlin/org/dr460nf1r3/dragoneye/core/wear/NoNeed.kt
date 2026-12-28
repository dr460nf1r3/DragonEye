package org.dr460nf1r3.dragoneye.core.wear

/** Why an alert needs no action. */
public enum class NoNeed {
    /** The server does not have it any more. */
    OVER,

    /** Somebody silenced or acknowledged it before. */
    SILENCED,

    /** Another alert or a time interval suppresses it. */
    SUPPRESSED,
}

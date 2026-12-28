package org.dr460nf1r3.dragoneye.core.wear

/** Why the phone did not try an action. */
public enum class Refusal {
    /** The app lock of the phone is on. */
    APP_LOCKED,

    /** The user turned the actions of the watch off. */
    TURNED_OFF,
    WATCH_LOCKED,
    WATCH_WITHOUT_LOCK,

    /** Grafana does not permit it to the user. */
    NOT_PERMITTED,

    /** The user deleted the profile. */
    NO_PROFILE,

    /** The phone does not understand the request. */
    INVALID,
}

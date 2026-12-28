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

    /** The clocks of the phone and the watch are too different, or the message is old. */
    WRONG_TIME,

    /** The phone could not save the ID of the action, so it could not know a copy of the message. */
    NOT_SAVED,

    /** The phone does not understand the request, or did it already. */
    INVALID,
}

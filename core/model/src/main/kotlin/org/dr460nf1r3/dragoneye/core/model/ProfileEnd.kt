package org.dr460nf1r3.dragoneye.core.model

/** Why the data of a profile can belong to somebody else from now on. */
public enum class ProfileEnd {
    /** The user removed the profile. Nothing of it stays. */
    DELETED,

    /** The user signed out. Only the choices of the profile stay. */
    SIGNED_OUT,

    /** The server ended the login. Data that only the same user can read again stays. */
    SESSION_ENDED,

    /** The profile has another Grafana. Only the choices of the profile stay. */
    MOVED,
}

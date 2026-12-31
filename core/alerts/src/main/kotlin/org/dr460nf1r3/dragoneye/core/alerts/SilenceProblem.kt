package org.dr460nf1r3.dragoneye.core.alerts

public enum class SilenceProblem {
    /** Alertmanager refuses a silence if each matcher also accepts an empty value. */
    MATCHES_EVERYTHING,
    INVALID_MATCHER,
    ENDS_TOO_EARLY,

    /** Alertmanager accepts a start in the past and starts the silence immediately, which the user did not choose. */
    STARTS_TOO_EARLY,

    /** Alertmanager accepts this, but the other operators then do not know the reason. */
    NO_COMMENT,

    /** Alertmanager accepts this, but the other operators then do not know whom to ask. */
    NO_CREATOR,
}

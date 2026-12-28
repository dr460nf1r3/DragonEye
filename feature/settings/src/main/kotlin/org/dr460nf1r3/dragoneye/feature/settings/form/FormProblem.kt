package org.dr460nf1r3.dragoneye.feature.settings.form

enum class FormProblem {
    MISSING,
    NOT_HTTPS,
    NOT_AN_ADDRESS,
    NO_OPENID,
    NO_NAME,
    SAME_NAME,
    SAME_SERVER,
    NOT_MINUTES,
    NOT_A_LIMIT,

    /** The app lock protects the value, and the user did not unlock. */
    LOCKED,
}

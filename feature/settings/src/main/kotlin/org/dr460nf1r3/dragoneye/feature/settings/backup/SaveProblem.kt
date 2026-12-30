package org.dr460nf1r3.dragoneye.feature.settings.backup

enum class SaveProblem {
    NOT_WRITTEN,

    /** The app could also not delete what it had written. */
    FILE_LEFT,
    NO_PICKER,
}

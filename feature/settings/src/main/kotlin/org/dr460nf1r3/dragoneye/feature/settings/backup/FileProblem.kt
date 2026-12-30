package org.dr460nf1r3.dragoneye.feature.settings.backup

enum class FileProblem {
    NO_BACKUP,

    /** A newer version of the app wrote it. */
    TOO_NEW,
    NOT_READ,
    NO_PICKER,
}

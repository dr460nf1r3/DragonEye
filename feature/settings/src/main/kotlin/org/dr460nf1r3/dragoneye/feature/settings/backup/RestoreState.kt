package org.dr460nf1r3.dragoneye.feature.settings.backup

data class RestoreState(
    /** Null while the sheet is closed. */
    val page: RestorePage? = null,
    /** The app has the profiles of the backup, so the onboarding is over. */
    val hasNewProfiles: Boolean = false,
)

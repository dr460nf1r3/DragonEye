package org.dr460nf1r3.dragoneye.feature.settings.backup

/** What the sheet for a new backup shows. No page has a password, because a page can end in a log. */
sealed interface CreatePage {
    data class Form(
        val profiles: Int,
        val isBusy: Boolean = false,
        val problem: CreateProblem? = null,
    ) : CreatePage

    /** The backup is complete, and only the user knows where it goes. */
    data class Ready(
        val isEncrypted: Boolean,
        /** The picker has to open now. It does not open again by itself after the user closed it. */
        val isPickerDue: Boolean = false,
        val isBusy: Boolean = false,
        val problem: SaveProblem? = null,
    ) : CreatePage

    data class Done(
        val isEncrypted: Boolean,
    ) : CreatePage

    /** The process that had the backup ended while the picker was open. */
    data class Lost(
        val isFileLeft: Boolean,
    ) : CreatePage
}

package org.dr460nf1r3.dragoneye.feature.settings.backup

import org.dr460nf1r3.dragoneye.core.backup.Backup
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** What the sheet for a restore shows. No page has a password, because a page can end in a log. */
sealed interface RestorePage {
    data object Reading : RestorePage

    data class Password(
        val isBusy: Boolean = false,
        val isWrong: Boolean = false,
    ) : RestorePage

    data class Unusable(
        val problem: FileProblem,
    ) : RestorePage

    data class Summary(
        val backup: Backup,
        /** How many profiles the restore deletes. */
        val ownProfiles: Int,
        val isBusy: Boolean = false,
        val refusal: UnlockResult.Refused? = null,
    ) : RestorePage

    /** A restore that another screen started. */
    data object Restoring : RestorePage

    data object Failed : RestorePage

    data class Done(
        val profiles: Int,
    ) : RestorePage
}

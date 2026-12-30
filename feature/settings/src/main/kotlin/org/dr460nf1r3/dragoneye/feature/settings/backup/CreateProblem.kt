package org.dr460nf1r3.dragoneye.feature.settings.backup

import org.dr460nf1r3.dragoneye.core.model.UnlockResult

sealed interface CreateProblem {
    data class Locked(
        val refusal: UnlockResult.Refused,
    ) : CreateProblem

    /** A store of the app could not be read. */
    data object NotCreated : CreateProblem
}

package org.dr460nf1r3.dragoneye.push.work

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.InvestigationEnd
import org.dr460nf1r3.dragoneye.core.notify.InvestigationRun
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey

/** Ends each attempt with the next one of the [ends], and then with a verdict. */
class ScriptedRun : InvestigationRun {
    val ends = mutableListOf<InvestigationEnd>()
    val attempts = mutableListOf<Attempt>()

    /** Happens during each attempt. */
    var during: suspend () -> Unit = {}

    override suspend fun investigate(
        profile: Profile,
        group: NotificationKey,
        isLastAttempt: Boolean,
    ): InvestigationEnd {
        attempts += Attempt(profile, group, isLastAttempt)
        during()
        return ends.removeFirstOrNull() ?: InvestigationEnd.Done
    }

    data class Attempt(
        val profile: Profile,
        val group: NotificationKey,
        val isLast: Boolean,
    )
}

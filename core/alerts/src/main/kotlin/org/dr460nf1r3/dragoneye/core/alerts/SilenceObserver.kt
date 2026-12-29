package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gets each answer about all silences of a profile, whichever part of the app asked. */
public fun interface SilenceObserver {
    public suspend fun onSilences(
        profile: Profile,
        answer: Outcome<List<Silence>>,
    )
}

package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gets all silences of a profile each time that a part of the app has read them. */
public fun interface SilenceObserver {
    public suspend fun onSilences(
        profile: Profile,
        silences: List<Silence>,
    )
}

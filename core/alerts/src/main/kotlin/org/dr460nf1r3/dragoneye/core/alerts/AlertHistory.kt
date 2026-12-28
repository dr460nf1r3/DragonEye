package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The alerts that the relay of a profile received. Without a relay URL, each call gives `NotFound`. */
public interface AlertHistory {
    public suspend fun find(
        profile: Profile,
        query: HistoryQuery,
    ): Outcome<HistoryPage>
}

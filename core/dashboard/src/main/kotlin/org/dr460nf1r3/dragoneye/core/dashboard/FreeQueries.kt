package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.FreeQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Queries that no dashboard has, in the own language of a data source. */
public interface FreeQueries {
    /**
     * Sends the [query] one time. Nobody knows if it only reads, so a query without a readable answer ends with
     * [org.dr460nf1r3.dragoneye.core.model.StackError.AnswerLost].
     */
    public suspend fun run(
        profile: Profile,
        query: FreeQuery,
    ): Outcome<PanelData>
}

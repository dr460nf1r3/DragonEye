package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Records each query and gives the [answer] of the test. */
class FakeAlertHistory(
    var answer: suspend (HistoryQuery) -> Outcome<HistoryPage>,
) : AlertHistory {
    val queries = mutableListOf<HistoryQuery>()

    override suspend fun find(
        profile: Profile,
        query: HistoryQuery,
    ): Outcome<HistoryPage> {
        queries += query
        return answer(query)
    }
}

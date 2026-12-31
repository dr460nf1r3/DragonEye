package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.FreeQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.FreeQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Records each query. It has no rows until the test sets an [answer], which can suspend to hold a query open. */
class FakeFreeQueries(
    var answer: suspend (FreeQuery) -> Outcome<PanelData> = {
        Outcome.Success(PanelData(frames = emptyList(), errors = emptyMap()))
    },
) : FreeQueries {
    val sent = mutableListOf<FreeQuery>()

    override suspend fun run(
        profile: Profile,
        query: FreeQuery,
    ): Outcome<PanelData> {
        sent += query
        return answer(query)
    }
}

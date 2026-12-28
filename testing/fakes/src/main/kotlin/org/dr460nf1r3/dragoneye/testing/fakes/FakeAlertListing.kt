package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.AlertListing
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

class FakeAlertListing : AlertListing {
    /** The content of each call with the dashboard that asked for it. */
    val requests = mutableListOf<Pair<AlertListContent, String>>()
    var answer: Outcome<AlertItems> = Outcome.Success(AlertItems(sections = emptyList(), count = 0))

    override suspend fun read(
        profile: Profile,
        content: AlertListContent,
        dashboard: String,
    ): Outcome<AlertItems> {
        requests += content to dashboard
        return answer
    }
}

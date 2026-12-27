package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

class FakePanelReader : PanelReader {
    var error: StackError? = null

    /** The readings of each dashboard. */
    val dashboards = mutableMapOf<String, List<PanelReading>>()

    override suspend fun panels(
        profile: Profile,
        uid: String,
    ): Outcome<List<Panel>> = error.orElse { dashboards[uid].orEmpty().map { it.panel } }

    override suspend fun read(
        profile: Profile,
        uid: String,
        panel: PanelKey,
    ): Outcome<PanelReading> =
        error.orElse { dashboards[uid]?.find { it.panel.key == panel } }.then { found ->
            found?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.NotFound)
        }
}

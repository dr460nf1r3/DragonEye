package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * Reads a single panel in the background, with the time window of the dashboard or with another one. A variable without
 * a value in the selection has the one of the dashboard. It neither writes a snapshot nor touches the results of an
 * open dashboard, which [DashboardViewer] keeps. A surface stores what it gets here without encryption, so no answer
 * has a part of a log line.
 */
public interface PanelReader {
    /** The panels of the dashboard, with one copy for each value of a repeat. */
    public suspend fun panels(
        profile: Profile,
        uid: String,
        selection: VariableSelection = VariableSelection(),
        window: TimeWindow? = null,
    ): Outcome<PanelList>

    /** `NotFound` if there is no such panel. Null if the answer can have a part of a log line or a span. */
    public suspend fun read(
        profile: Profile,
        uid: String,
        panel: PanelKey,
        selection: VariableSelection = VariableSelection(),
        window: TimeWindow? = null,
    ): Outcome<PanelReading?>
}

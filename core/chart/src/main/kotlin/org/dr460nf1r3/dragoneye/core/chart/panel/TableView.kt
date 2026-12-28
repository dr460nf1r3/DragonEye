package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** What a table needs besides its own fields. With a [touch], a tap opens a row. */
@Immutable
internal data class TableView(
    val window: LongRange?,
    val touch: PanelTouch?,
    /** The fields of the tables in a row, which have the options of the panel. */
    val fieldsOf: (List<Frame>) -> StableList<PanelField>,
)

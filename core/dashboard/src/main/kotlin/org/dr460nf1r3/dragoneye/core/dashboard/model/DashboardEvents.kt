package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isEndOfEarlierValue

public data class DashboardEvents(
    val byPanel: Map<PanelKey, List<ChartEvent>> = emptyMap(),
    val notices: List<EventNotice> = emptyList(),
) {
    private val EventNotice.error: StackError?
        get() =
            when (this) {
                is EventNotice.Failed -> {
                    error
                }

                is EventNotice.AlertsFailed -> {
                    error
                }

                is EventNotice.Limited,
                is EventNotice.Unfiltered,
                is EventNotice.Unsupported,
                EventNotice.AlertsIncomplete,
                -> {
                    null
                }
            }

    /** False if a query gave no answer. A denial is an answer, because the user must not see the events. */
    val isComplete: Boolean get() = notices.all { it.error?.isEndOfEarlierValue != false }
}

package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import java.time.Instant

/** The last answer stays while the next query runs and also if it fails. */
@Immutable
internal data class ConsoleResult(
    val answer: Answer? = null,
    val isRunning: Boolean = false,
    val problem: StackError? = null,
) {
    data class Answer(
        val query: ConsoleQuery,
        val panel: Panel,
        val data: PanelData,
        val range: TimeRange,
        val readAt: Instant,
    )
}

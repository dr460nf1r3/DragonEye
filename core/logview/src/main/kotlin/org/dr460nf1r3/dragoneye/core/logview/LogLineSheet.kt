package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import java.time.ZoneId

/**
 * Shows the line above its list. A filter changes the list, so the sheet closes and does not cover it. It also closes
 * before the lines around the line open, so the way back leads to the list. A place that cannot change its query, for
 * example a panel, has no [onFilter], and one that cannot leave has no [onShowSurrounding].
 */
@Composable
public fun LogLineSheet(
    line: LogLine,
    zone: ZoneId,
    onDismiss: () -> Unit,
    onShowSurrounding: ((LogLine) -> Unit)? = null,
    onFilter: ((LineFilterRequest) -> Unit)? = null,
) {
    ChoiceSheet(onDismiss) { onClose ->
        LogLineDetail(
            line = line,
            zone = zone,
            onClose = onClose,
            onShowSurrounding = onShowSurrounding?.after(onDismiss),
            onFilter = onFilter?.after(onDismiss),
        )
    }
}

private fun <T> ((T) -> Unit).after(first: () -> Unit): (T) -> Unit =
    { value ->
        first()
        this(value)
    }

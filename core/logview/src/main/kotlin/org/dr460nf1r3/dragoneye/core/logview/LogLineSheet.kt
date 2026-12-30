package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import java.time.ZoneId

/**
 * Shows the line above its list. A filter changes the list, so the sheet closes and does not cover it. A place that
 * cannot change its query, for example a panel, has no [onFilter].
 */
@Composable
public fun LogLineSheet(
    line: LogLine,
    zone: ZoneId,
    onDismiss: () -> Unit,
    onFilter: ((LineFilterRequest) -> Unit)? = null,
) {
    val closeAndFilter =
        onFilter?.let { filter ->
            { request: LineFilterRequest ->
                onDismiss()
                filter(request)
            }
        }
    ChoiceSheet(onDismiss) { onClose ->
        LogLineDetail(line = line, zone = zone, onClose = onClose, onFilter = closeAndFilter)
    }
}

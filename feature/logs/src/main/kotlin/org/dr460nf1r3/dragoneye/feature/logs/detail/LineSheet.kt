package org.dr460nf1r3.dragoneye.feature.logs.detail

import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import java.time.ZoneId

/** Shows the line above the list. A filter changes the list, so the sheet closes and does not cover it. */
@Composable
internal fun LineSheet(
    line: LogLine,
    zone: ZoneId,
    onFilter: (LineFilterRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismiss) {
        LineDetail(
            line = line,
            zone = zone,
            onFilter = { request ->
                onDismiss()
                onFilter(request)
            },
        )
    }
}

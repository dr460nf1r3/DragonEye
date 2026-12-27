package org.dr460nf1r3.dragoneye.feature.notifications.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

/** The height of a touch target, so no invisible space makes a gap around a button larger. */
internal val BUTTON_HEIGHT = 48.dp

/** A state of the notifications. The [content] has the buttons for what the user can do about it. */
@Composable
internal fun NoticeCard(
    notice: Notice,
    modifier: Modifier = Modifier,
    content: (@Composable FlowRowScope.() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp)) {
            StatusMark(notice.severity, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(notice.title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(notice.text, style = MaterialTheme.typography.bodyMedium)
                content?.let { buttons ->
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = buttons,
                    )
                }
            }
        }
    }
}

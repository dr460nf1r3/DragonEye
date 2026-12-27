package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.health.report.Fact

/** What needs attention in a card. The [content] is what the user can do about it. */
@Composable
internal fun MarkedLine(
    fact: Fact,
    severity: Severity,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(severity)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = color,
        contentColor = onColor,
        modifier = modifier.padding(horizontal = 8.dp).fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(8.dp).semantics(mergeDescendants = true) {},
        ) {
            StatusMark(severity, contentDescription = null, size = 24.dp)
            Column {
                Text(fact.label, style = MaterialTheme.typography.titleSmallEmphasized)
                Text(fact.value, style = MaterialTheme.typography.bodyMedium)
                content()
            }
        }
    }
}

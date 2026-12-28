package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics

/** A [name] above its [value]. TalkBack reads them together. */
@Composable
public fun Fact(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    nameColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(name, color = nameColor, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A [name] with its value as [content] at the other end of the line. A long value is in the line below. */
@Composable
public fun FactRow(
    name: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

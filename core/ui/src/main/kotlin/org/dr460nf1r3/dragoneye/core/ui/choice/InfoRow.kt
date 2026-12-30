package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The height of a ListRow with two lines.
private val HEIGHT = 72.dp

/** A row that only shows something. It looks like a [ListRow] and does not react to a touch. */
@Composable
public fun InfoRow(
    name: String,
    hint: String,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = singleRowShapes(),
) {
    val spacing = MaterialTheme.spacing
    Surface(
        color = rowColors().containerColor,
        shape = shapes.shape,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier =
                Modifier
                    .heightIn(min = HEIGHT)
                    .padding(horizontal = spacing.cardPadding, vertical = spacing.itemGap),
        ) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

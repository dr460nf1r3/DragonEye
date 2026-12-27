package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The name of the rows below it. The end of the [detail] says the most if it is the path of a file. */
@Composable
internal fun GroupTitle(
    name: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
    ) {
        Text(name, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMediumEmphasized)
        Text(
            text = detail,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem

/**
 * The name of the rows below it, and their [state] in one sentence. The end of the [detail] says the most if it is the
 * path of a file.
 */
@Composable
internal fun GroupTitle(
    name: String,
    detail: String,
    modifier: Modifier = Modifier,
    state: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .headingItem(isFirst = false),
    ) {
        SectionHeading(name)
        Text(
            text = detail,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (state != null) {
            Text(
                text = state,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

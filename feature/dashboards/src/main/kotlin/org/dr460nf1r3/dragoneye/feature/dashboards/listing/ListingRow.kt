package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LINES_IN_FULL_SCREEN = 4

// The first detail is the most important one, and a large font needs a second line for it.
private const val LINES_OF_FIRST_DETAIL = 2

// A finger needs this height.
private val ROW_HEIGHT = 48.dp
private val MARK_SIZE = 24.dp

/** An entry of a list panel. The [details] that are empty are left out. Without [onClick] the entry leads nowhere. */
@Composable
internal fun ListingRow(
    title: String,
    details: ListingDetails,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    state: Severity? = null,
) {
    val tap =
        if (onClick == null) Modifier else Modifier.clickable(onClickLabel = clickLabel, onClick = onClick)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .then(tap)
                .heightIn(min = ROW_HEIGHT)
                .padding(vertical = MaterialTheme.spacing.lineGap),
    ) {
        state?.let { StatusMark(it, contentDescription = null, size = MARK_SIZE) }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isLarge) LINES_IN_FULL_SCREEN else 1,
                overflow = TextOverflow.Ellipsis,
            )
            details.values.filter { it.isNotBlank() }.forEachIndexed { index, detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines =
                        when {
                            isLarge -> LINES_IN_FULL_SCREEN
                            index == 0 -> LINES_OF_FIRST_DETAIL
                            else -> 1
                        },
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The title of the lines below it. */
@Composable
internal fun ListingHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.secondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = MaterialTheme.spacing.lineGap)
                .semantics { heading() },
    )
}

/** A message in place of the entries of a section. */
@Composable
internal fun ListingNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.lineGap),
    )
}

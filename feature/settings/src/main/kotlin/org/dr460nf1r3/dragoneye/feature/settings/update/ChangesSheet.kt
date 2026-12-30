package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.address.ReleasePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.update.ChangelogLine
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun ChangesSheet(
    changes: Changes,
    onDismiss: () -> Unit,
    onOpenPage: (ReleasePage) -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose -> ChangesContent(changes, onOpenPage, onClose) }
}

@Composable
internal fun ChangesContent(
    changes: Changes,
    onOpenPage: (ReleasePage) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_updates_news_in, changes.version),
        onClose = onClose,
        modifier = modifier,
        explanation = changes.page?.let { stringResource(R.string.settings_updates_source) },
    ) {
        if (changes.lines.isEmpty()) {
            Text(stringResource(R.string.settings_updates_no_text))
        } else {
            ChangesList(changes)
        }
        if (changes.hasVersionsBetween) {
            Text(
                text = stringResource(R.string.settings_updates_between),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        changes.page?.let { page ->
            Button(
                onClick = { onOpenPage(page) },
                modifier = Modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) { Text(stringResource(R.string.settings_updates_page)) }
        }
    }
}

// The text can be from another person, so it is only text here and nothing in it reacts to a touch.
@Composable
private fun ChangesList(changes: Changes) {
    val spacing = MaterialTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
        changes.lines.forEachIndexed { index, line ->
            when (line) {
                is ChangelogLine.Heading -> {
                    val gap = spacing.partGap - spacing.itemGap
                    SectionHeading(line.text, if (index == 0) Modifier else Modifier.padding(top = gap))
                }

                is ChangelogLine.Item -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.iconGap)) {
                        Text("•")
                        Text(line.text)
                    }
                }

                is ChangelogLine.Text -> {
                    Text(line.text)
                }
            }
        }
    }
}

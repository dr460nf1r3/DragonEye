package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.model.serverLine
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val MAX_PROPOSALS = 6

/** The chosen tags are chips. The [known] ones of other annotations are proposals that match what the user writes. */
@Composable
internal fun TagFields(
    input: TagInput,
    known: StableList<String>,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        OutlinedTextField(
            state = input.text,
            label = { Text(stringResource(R.string.dashboards_annotation_tag)) },
            trailingIcon = {
                IconButton(onClick = { input.complete() }, enabled = input.text.text.isNotBlank()) {
                    Icon(
                        painter = painterResource(Icons.drawable.ui_add),
                        contentDescription = stringResource(R.string.dashboards_annotation_tag_add),
                    )
                }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            onKeyboardAction = { input.complete() },
            modifier = Modifier.fillMaxWidth(),
        )
        val typed = input.text.text.trim()
        val proposals = known.filter { it !in input.tags && it.contains(typed, ignoreCase = true) }.take(MAX_PROPOSALS)
        if (input.tags.isNotEmpty() || proposals.isNotEmpty()) {
            ChipRow {
                input.tags.forEach { tag -> TagChip(tag, onRemove = { input.remove(tag) }) }
                proposals.forEach { tag ->
                    SuggestionChip(
                        onClick = {
                            input.text.clearText()
                            input.add(tag)
                        },
                        label = { Text(serverLine(tag), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TagChip(
    tag: String,
    onRemove: () -> Unit,
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(serverLine(tag), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = {
            Icon(
                painter = painterResource(Icons.drawable.ui_clear),
                contentDescription = stringResource(R.string.dashboards_annotation_tag_remove, serverLine(tag)),
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
    )
}

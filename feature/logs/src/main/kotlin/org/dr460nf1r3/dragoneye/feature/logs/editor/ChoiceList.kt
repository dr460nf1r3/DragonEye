package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.state.AwaitedContent
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R

/** The entries of the [choices] that have the [search] in them, below the [content]. A label can have many values. */
@Composable
internal fun ChoiceList(
    title: String,
    choices: LabelChoices,
    search: String,
    @StringRes emptyHint: Int,
    onChoose: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** What the user wrote, if it can be an entry too. */
    own: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shown =
        remember(choices, search) { choices.entries?.filter { it.contains(search.trim(), ignoreCase = true) } }
    val rows = shown.orEmpty() + listOfNotNull(own)
    ChoicePage(title = title, onClose = onClose, modifier = modifier) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
                    modifier = Modifier.padding(bottom = MaterialTheme.spacing.partGap),
                    content = content,
                )
            }
            rows(rows, own, onChoose)
            notice(choices, emptyHint.takeIf { rows.isEmpty() && search.isEmpty() })
        }
    }
}

private fun LazyListScope.rows(
    rows: List<String>,
    own: String?,
    onChoose: (String) -> Unit,
) {
    itemsIndexed(rows, key = { _, value -> value }) { index, value ->
        ListRow(
            onClick = { onChoose(value) },
            shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size),
            modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
        ) {
            val shown = remember(value) { visibleName(value) }
            val row = if (value == own) stringResource(R.string.logs_use, shown) else shown
            Text(row)
        }
    }
}

private fun LazyListScope.notice(
    choices: LabelChoices,
    @StringRes emptyHint: Int?,
) {
    val isLoading = choices.entries == null
    if (!isLoading && choices.error == null && emptyHint == null) return
    item {
        AwaitedContent(isLoading) {
            if (choices.error != null) {
                Text(stringResource(R.string.logs_names_missing, choices.error.message().explanation))
            } else if (emptyHint != null) {
                Text(stringResource(emptyHint))
            }
        }
    }
}

/** For a text that Loki compares with each character. */
@Composable
internal fun LiteralField(
    text: TextFieldState,
    @StringRes label: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes problem: Int? = null,
) {
    OutlinedTextField(
        state = text,
        label = { Text(stringResource(label)) },
        supportingText = problem?.let { { Text(stringResource(it)) } },
        isError = problem != null,
        keyboardOptions = literalKeyboard,
        onKeyboardAction = { onDone() },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = CircleShape,
        modifier = modifier.fillMaxWidth(),
    )
}

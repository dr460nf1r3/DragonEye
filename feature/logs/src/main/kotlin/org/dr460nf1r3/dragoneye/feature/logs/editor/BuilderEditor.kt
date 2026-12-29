package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.ui.label.RemovableChip
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.MaxChipWidth
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** One chip for each matcher of the selector, and the filters behind the pipe. */
@Composable
internal fun BuilderEditor(
    query: BuilderQuery,
    choices: LabelChoices,
    onAsk: AskLabels,
    onChange: (BuilderQuery) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val matchers = query.matchers
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        ChipRow {
            matchers.forEachIndexed { index, matcher -> MatcherChip(matcher, onClick = { open = index }) }
            AddLabelChip(onClick = { open = matchers.size })
        }
        LineFilterField(onAdd = { onChange(query.copy(lineFilters = query.lineFilters + it)) })
        if (query.lineFilters.isNotEmpty() || query.labelFilters.isNotEmpty()) FilterChips(query, onChange)
    }
    open?.let { index ->
        val others = matchers.filterIndexed { i, _ -> i != index }
        val close = { open = null }
        MatcherSheet(
            matcher = matchers.getOrNull(index),
            choices = choices,
            onAsk = { label -> onAsk(label, others) },
            onDone = { matcher ->
                close()
                onChange(query.copy(matchers = matchers.take(index) + matcher + matchers.drop(index + 1)))
            },
            onRemove = {
                close()
                onChange(query.copy(matchers = others))
            },
            onDismiss = close,
        )
    }
}

@Composable
private fun MatcherChip(
    matcher: LabelMatcher,
    onClick: () -> Unit,
) {
    InputChip(
        selected = true,
        onClick = onClick,
        label = {
            Text(remember(matcher) { visibleQuery(matcher.toString()) }, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        shape = CircleShape,
        modifier = Modifier.widthIn(max = MaxChipWidth),
    )
}

@Composable
private fun AddLabelChip(onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(R.string.logs_add_label)) },
        leadingIcon = {
            Icon(
                painter = painterResource(Icons.drawable.ui_add),
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        shape = CircleShape,
    )
}

@Composable
private fun FilterChips(
    query: BuilderQuery,
    onChange: (BuilderQuery) -> Unit,
) {
    ChipRow {
        query.lineFilters.forEachIndexed { index, filter ->
            FilterChip(filter.toString()) { onChange(query.copy(lineFilters = query.lineFilters.without(index))) }
        }
        query.labelFilters.forEachIndexed { index, filter ->
            FilterChip("| $filter") { onChange(query.copy(labelFilters = query.labelFilters.without(index))) }
        }
    }
}

@Composable
private fun FilterChip(
    filter: String,
    onRemove: () -> Unit,
) {
    val shown = remember(filter) { visibleQuery(filter) }
    RemovableChip(
        text = shown,
        description = stringResource(R.string.logs_remove_filter, shown),
        onRemove = onRemove,
        modifier = Modifier.widthIn(max = MaxChipWidth),
    )
}

private fun <T> List<T>.without(index: Int): List<T> = filterIndexed { i, _ -> i != index }

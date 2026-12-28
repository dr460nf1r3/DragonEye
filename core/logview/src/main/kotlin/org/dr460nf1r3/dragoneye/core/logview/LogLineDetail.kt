package org.dr460nf1r3.dragoneye.core.logview

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.LineField
import org.dr460nf1r3.dragoneye.core.logs.line.fieldsOf
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val MARK = 56.dp

/**
 * Everything about one line. It can have thousands of fields, so the list is lazy. Without [onFilter], the user can
 * only copy a label.
 */
@Composable
public fun LogLineDetail(
    line: LogLine,
    zone: ZoneId,
    modifier: Modifier = Modifier,
    onFilter: ((LineFilterRequest) -> Unit)? = null,
) {
    val spacing = MaterialTheme.spacing
    val margin = spacing.sheetMargin
    val parts = remember(line) { partsOf(line.text) }
    val fields = remember(line) { fieldsOf(line.text) }
    val copy = rememberCopy()
    LazyColumn(
        contentPadding = PaddingValues(start = margin, end = margin, bottom = margin),
        modifier = modifier.fillMaxWidth(),
    ) {
        item { Title(line, zone) }
        item { CopyLine(line.text, copy, Modifier.padding(top = spacing.partGap)) }
        heading(R.string.logview_line)
        itemsIndexed(parts) { index, part -> TextPart(part, isFirst = index == 0, isLast = index == parts.lastIndex) }
        labels(
            title = R.string.logview_stream,
            labels = line.stream.labels,
            place = FilterPlace.SELECTOR,
            onCopy = copy,
            onFilter = onFilter,
        )
        labels(
            title = R.string.logview_metadata,
            labels = line.metadata,
            place = FilterPlace.PIPELINE,
            onCopy = copy,
            onFilter = onFilter,
        )
        labels(
            title = R.string.logview_parsed,
            labels = line.parsed,
            place = FilterPlace.PIPELINE,
            onCopy = copy,
            onFilter = onFilter,
        )
        fields(fields, copy)
    }
}

@Composable
private fun Title(
    line: LogLine,
    zone: ZoneId,
) {
    val level = remember(line) { line.level }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        ) {
            level?.let { StatusMark(it.look, contentDescription = null, size = MARK) }
            Text(
                text = stringResource(level?.title ?: R.string.logview_log_line),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
        Text(timeText(zone).moment(line.time, ChronoUnit.NANOS), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CopyLine(
    text: String,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (text.canBeCopied()) {
        Button(onClick = { onCopy(text) }, modifier = modifier) { Text(stringResource(R.string.logview_copy_line)) }
    } else {
        Text(stringResource(R.string.logview_too_long), modifier)
    }
}

@Composable
private fun TextPart(
    text: String,
    isFirst: Boolean,
    isLast: Boolean,
) {
    val padding = MaterialTheme.spacing.cardPadding
    SelectionContainer(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, partShape(isFirst, isLast)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier =
                Modifier
                    .padding(horizontal = padding)
                    .padding(top = if (isFirst) padding else 0.dp, bottom = if (isLast) padding else 0.dp),
        )
    }
}

// All parts together look like one card.
@Composable
@ReadOnlyComposable
private fun partShape(
    isFirst: Boolean,
    isLast: Boolean,
): Shape {
    val none = CornerSize(0.dp)
    val whole: CornerBasedShape = MaterialTheme.shapes.large
    val top = if (isFirst) whole else whole.copy(topStart = none, topEnd = none)
    return if (isLast) top else top.copy(bottomStart = none, bottomEnd = none)
}

private fun LazyListScope.heading(
    @StringRes title: Int,
) {
    item { SectionHeading(stringResource(title), Modifier.headingItem(isFirst = false)) }
}

private fun LazyListScope.labels(
    @StringRes title: Int,
    labels: Map<String, String>,
    place: FilterPlace,
    onCopy: (String) -> Unit,
    onFilter: ((LineFilterRequest) -> Unit)?,
) {
    if (labels.isEmpty()) return
    heading(title)
    itemsIndexed(labels.toList()) { index, (name, value) ->
        ValueRow(
            name = name,
            value = value,
            index = index,
            onCopy = onCopy,
            onFilter =
                onFilter?.let { filter ->
                    { filter(LineFilterRequest(label = name, value = value, place = place, isWanted = it)) }
                },
        )
    }
}

private fun LazyListScope.fields(
    fields: List<LineField>,
    onCopy: (String) -> Unit,
) {
    if (fields.isEmpty()) return
    heading(R.string.logview_fields)
    itemsIndexed(fields) { index, field ->
        ValueRow(name = field.name, value = field.value, index = index, onCopy = onCopy, onFilter = null)
    }
}

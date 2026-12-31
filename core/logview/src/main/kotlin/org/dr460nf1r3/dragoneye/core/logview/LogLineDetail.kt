package org.dr460nf1r3.dragoneye.core.logview

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.LineField
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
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
 * only copy a label. A null [onClose] is for a pane. The [onShowSurrounding] opens the lines before and after the line.
 */
@Composable
public fun LogLineDetail(
    line: LogLine,
    zone: ZoneId,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onShowSurrounding: ((LogLine) -> Unit)? = null,
    onFilter: ((LineFilterRequest) -> Unit)? = null,
) {
    val level = remember(line) { line.level }
    val content = rememberContent(line.text)
    val parts = content?.parts.orEmpty()
    val copy = rememberCopy()
    ChoicePage(
        title = stringResource(level?.title ?: R.string.logview_log_line),
        onClose = onClose,
        modifier = modifier,
        explanation = timeText(zone).moment(line.time, ChronoUnit.NANOS),
        mark = level?.let { { StatusMark(it.look, contentDescription = null, size = MARK) } },
    ) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            item { LineButtons(line = line, onCopy = copy, onShowSurrounding = onShowSurrounding) }
            heading(R.string.logview_line)
            itemsIndexed(parts) { index, part ->
                TextPart(part, isFirst = index == 0, isLast = index == parts.lastIndex)
            }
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
            fields(content?.fields.orEmpty(), copy)
        }
    }
}

@Composable
private fun LineButtons(
    line: LogLine,
    onCopy: (String) -> Unit,
    onShowSurrounding: ((LogLine) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isCopyable = line.text.canBeCopied()
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        if (!isCopyable) Text(stringResource(R.string.logview_too_long))
        ChipRow {
            if (isCopyable) FirstButton(stringResource(R.string.logview_copy_line), onClick = { onCopy(line.text) })
            if (onShowSurrounding != null) {
                SecondButton(stringResource(R.string.logview_surrounding), onClick = { onShowSurrounding(line) })
            }
        }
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

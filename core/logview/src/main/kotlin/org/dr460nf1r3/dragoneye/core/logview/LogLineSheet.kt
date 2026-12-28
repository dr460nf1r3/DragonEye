package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.fieldsOf
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime

/** Everything about one [line]: the full text, all labels in their groups and the fields in the text. */
@Composable
public fun LogLineSheet(
    line: LogLine,
    time: ShownTime,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { LogLineDetail(line, time) }
}

/** The user can select each text to copy it. */
@Composable
internal fun LogLineDetail(
    line: LogLine,
    time: ShownTime,
    modifier: Modifier = Modifier,
) {
    val level = remember(line) { line.level }
    val fields = remember(line) { fieldsOf(line.text) }
    SelectionContainer(modifier) {
        SheetColumn(gap = MaterialTheme.spacing.sectionGap) {
            Section(lineHeading(line, time, level)) {
                Text(line.text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
            LabelSection(stringResource(R.string.logview_stream), Labels(line.stream.labels))
            LabelSection(stringResource(R.string.logview_metadata), Labels(line.metadata))
            LabelSection(stringResource(R.string.logview_parsed), Labels(line.parsed))
            if (fields.isNotEmpty()) {
                Section(stringResource(R.string.logview_fields)) {
                    fields.forEach { Fact(name = it.name, value = it.value) }
                }
            }
        }
    }
}

@Composable
private fun LabelSection(
    title: String,
    labels: Labels,
) {
    if (labels.values.isNotEmpty()) Section(title) { LabelChips(labels) }
}

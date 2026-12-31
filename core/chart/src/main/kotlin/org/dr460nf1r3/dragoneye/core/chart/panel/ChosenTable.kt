package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.filterable
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.label.RemovableChip
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.share.isInPicture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The filters of the user above the [table] with the columns of these [fields], and the sheet that changes them. A null
 * [control] is for a table that the user only reads. Nobody can touch a picture, so it only has the chips.
 */
@Composable
internal fun ChosenTable(
    control: TableControl?,
    fields: StableList<PanelField>,
    isWithoutMatch: Boolean,
    modifier: Modifier = Modifier,
    table: @Composable (Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        if (control != null) {
            FilterChips(control, fields)
            if (!isInPicture) FilterSheet(control, fields)
        }
        if (control != null && isWithoutMatch) {
            NoMatch(onRemove = control::removeFilters.takeUnless { isInPicture }, modifier = Modifier.weight(1f))
        } else {
            table(Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
private fun FilterChips(
    control: TableControl,
    fields: StableList<PanelField>,
) {
    val choices = control.choices
    val active = fields.filterable().filter { it.name in choices.filters }
    if (active.isEmpty() && choices.search.isBlank()) return
    ChipRow {
        if (choices.search.isNotBlank()) {
            FilterChip(
                name = stringResource(R.string.chart_filter_search_name),
                value = choices.search.trim(),
                onRemove = control::clearSearch,
            )
        }
        active.forEach { field ->
            val texts = choices.filters[field.name].orEmpty()
            FilterChip(
                name = field.name,
                value =
                    texts.singleOrNull()?.let { shownFilterText(it) }
                        ?: pluralStringResource(R.plurals.chart_filter_values, count = texts.size, texts.size),
                onRemove = { control.removeFilter(field.name) },
            )
        }
    }
}

@Composable
private fun FilterChip(
    name: String,
    value: String,
    onRemove: () -> Unit,
) {
    RemovableChip(
        text = PillText(name = "$name: ", value = value),
        description = stringResource(R.string.chart_filter_remove),
        onRemove = onRemove,
    )
}

@Composable
private fun NoMatch(
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    PanelMessage(
        severity = Severity.NEUTRAL,
        title = stringResource(R.string.chart_filter_no_match),
        isLarge = true,
        modifier = modifier,
    ) {
        onRemove?.let { SecondButton(stringResource(R.string.chart_filter_remove_all), it) }
    }
}

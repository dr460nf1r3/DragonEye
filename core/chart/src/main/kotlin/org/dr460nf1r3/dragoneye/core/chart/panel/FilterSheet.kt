package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.TableControl.FilterPage
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.distinctTexts
import org.dr460nf1r3.dragoneye.core.chart.data.filterable
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.choice.CheckRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.choice.SelectRow
import org.dr460nf1r3.dragoneye.core.ui.choice.hasWordsOf
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.PageStack
import org.dr460nf1r3.dragoneye.core.ui.state.AwaitedContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LONG_LIST = 8

/** Each change applies at once, so the user sees behind the sheet what is left. */
@Composable
internal fun FilterSheet(
    control: TableControl,
    fields: StableList<PanelField>,
) {
    val columns = remember(fields) { StableList(fields.filterable()) }
    val names = columns.map { it.name }
    val pages = StableList(control.pages.filter { it !is FilterPage.Column || it.name in names })
    if (pages.isEmpty()) return
    ChoiceSheet(onDismiss = control::close) { onClose ->
        PageStack(pages, onBack = control::goBack) { page ->
            FilterPageContent(page = page, control = control, columns = columns, onClose = onClose)
        }
    }
}

@Composable
internal fun FilterPageContent(
    page: FilterPage,
    control: TableControl,
    columns: StableList<PanelField>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (page) {
        FilterPage.Overview -> {
            ChoicePage(title = stringResource(R.string.chart_filter), onClose = onClose, modifier = modifier) {
                FilterList(control, columns)
            }
        }

        is FilterPage.Column -> {
            columns.find { it.name == page.name }?.let { field ->
                ChoicePage(title = page.name, onClose = onClose, modifier = modifier) {
                    FilterValues(field, control)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.FilterList(
    control: TableControl,
    columns: StableList<PanelField>,
) {
    val choices = control.choices
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = Modifier.weight(1f, fill = false),
    ) {
        item { SearchField(control.search, stringResource(R.string.chart_filter_search)) }
        items(columns) { field ->
            val texts = choices.filters[field.name].orEmpty().map { shownFilterText(it) }
            SelectRow(
                name = field.name,
                value = texts.joinToString().ifEmpty { stringResource(R.string.chart_filter_all) },
                onOpen = { control.open(field.name) },
            )
        }
        item {
            SecondButton(
                text = stringResource(R.string.chart_filter_reset),
                onClick = control::removeFilters,
                isEnabled = choices.filters.isNotEmpty() || choices.search.isNotEmpty(),
                modifier = Modifier.padding(top = MaterialTheme.spacing.itemGap),
            )
        }
    }
}

// A value that a refresh removed is still there while it is chosen, because the user could not turn it off otherwise.
@Composable
private fun ColumnScope.FilterValues(
    field: PanelField,
    control: TableControl,
) {
    val chosen = control.choices.filters[field.name].orEmpty()
    val search = rememberTextFieldState()
    val texts = rememberCalculated(field) { StableList(field.distinctTexts()) }
    AwaitedContent(isLoading = texts == null, modifier = Modifier.weight(1f, fill = false)) {
        val all = texts.orEmpty()
        val typed = search.text.toString()
        val gone = remember(texts, chosen) { all.toSet().let { known -> chosen.filterNot { it in known } } }
        val matching =
            rememberCalculated(texts, gone, typed) {
                StableList((gone + all).filter { typed.isBlank() || it.hasWordsOf(typed) })
            }
        if (all.size > LONG_LIST) SearchField(search, stringResource(R.string.chart_filter_search_values))
        if (matching?.isEmpty() == true) Text(stringResource(R.string.chart_filter_no_values))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            itemsIndexed(matching.orEmpty()) { index, text ->
                CheckRow(
                    name = shownFilterText(text),
                    isChosen = text in chosen,
                    onToggle = { control.toggle(column = field.name, text = text) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = matching.orEmpty().size),
                )
            }
        }
    }
}

/** A missing value has no text that the user could see. */
@Composable
@ReadOnlyComposable
internal fun shownFilterText(text: String): String = text.ifEmpty { stringResource(R.string.chart_filter_empty) }

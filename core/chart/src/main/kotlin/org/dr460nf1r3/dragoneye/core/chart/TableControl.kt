package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.chart.data.TableChoices
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort

/** The order and the filters that the user gives the table of a panel, and the sheet with the filters. */
@Stable
public class TableControl internal constructor(
    start: Saved = Saved(),
) {
    /** The place of the shown frame in the result. */
    internal var frame: Int by mutableIntStateOf(start.frame)
        private set
    internal val search = TextFieldState(start.search)
    private var sort by mutableStateOf(start.sort)
    private var filters by mutableStateOf(start.filters)

    /** The open pages of the sheet. */
    internal var pages: List<FilterPage> by mutableStateOf(start.pages)
        private set

    internal val choices: TableChoices get() = TableChoices(sort, search.text.toString(), filters)

    public fun openFilters() {
        pages = listOf(FilterPage.Overview)
    }

    internal fun open(column: String) {
        pages += FilterPage.Column(column)
    }

    internal fun goBack() {
        pages = pages.dropLast(1)
    }

    internal fun close() {
        pages = emptyList()
    }

    /** The columns of another frame have nothing to do with the ones before. */
    internal fun showFrame(place: Int) {
        if (place == frame) return
        frame = place
        sort = null
        removeFilters()
    }

    /** Upwards, then downwards, and then the order of the panel again. */
    internal fun sortBy(column: String) {
        val last = sort?.takeIf { it.column == column }
        sort = if (last?.isDescending == true) null else Sort(column, isDescending = last != null)
    }

    internal fun toggle(
        column: String,
        text: String,
    ) {
        val chosen = filters[column].orEmpty()
        val next = if (text in chosen) chosen - text else chosen + text
        filters = if (next.isEmpty()) filters - column else filters + (column to next)
    }

    internal fun removeFilter(column: String) {
        filters -= column
    }

    internal fun clearSearch() {
        search.clearText()
    }

    internal fun removeFilters() {
        filters = emptyMap()
        search.clearText()
    }

    @Serializable
    internal sealed interface FilterPage {
        @Serializable
        data object Overview : FilterPage

        /** The values of the column with this [name]. */
        @Serializable
        data class Column(
            val name: String,
        ) : FilterPage
    }

    /** What is left when Android ends the app. */
    @Serializable
    internal data class Saved(
        val frame: Int = 0,
        val sort: Sort? = null,
        val search: String = "",
        val filters: Map<String, Set<String>> = emptyMap(),
        val pages: List<FilterPage> = emptyList(),
    )

    internal companion object {
        val SAVER: Saver<TableControl, String> =
            Saver(
                save = { control ->
                    val (sort, search, filters) = control.choices
                    val saved =
                        Saved(
                            frame = control.frame,
                            sort = sort,
                            search = search,
                            filters = filters,
                            pages = control.pages,
                        )
                    Json.encodeToString(saved)
                },
                restore = { TableControl(Json.decodeFromString(it)) },
            )
    }
}

/** Stays while the panel is open, also after a rotation. */
@Composable
public fun rememberTableControl(): TableControl = rememberSaveable(saver = TableControl.SAVER) { TableControl() }

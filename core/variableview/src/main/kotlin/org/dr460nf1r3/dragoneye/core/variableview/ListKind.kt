package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable

/** What a list of options has besides the options. */
@Immutable
internal data class ListKind(
    val isMulti: Boolean = false,
    /** True if the first entry stands for all options. */
    val hasAll: Boolean = false,
    /** True if a text that is not an option can be a value. */
    val isOpenForText: Boolean = false,
    /** True if the data source searches, so the options already belong to the text in the search field. */
    val isSearched: Boolean = false,
)

package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** The open pages of the sheet of the variables. The last one is visible, and the sheet is closed without a page. */
@Stable
public class VariablePages internal constructor(
    state: MutableState<List<VariablePage>>,
) {
    internal var stack by state

    public fun open(page: VariablePage) {
        stack = listOf(page)
    }
}

/** The open pages stay when Android creates the screen again. */
@Composable
public fun rememberVariablePages(): VariablePages {
    val state = rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(emptyList<VariablePage>()) }
    return remember(state) { VariablePages(state) }
}

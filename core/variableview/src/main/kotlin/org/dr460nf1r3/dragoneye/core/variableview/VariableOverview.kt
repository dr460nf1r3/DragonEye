package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** All [variables] with their values. */
@Composable
internal fun VariableOverview(
    title: String,
    variables: StableList<ResolvedVariable>,
    section: SectionKey?,
    isResettable: Boolean,
    onOpen: (VariablePage) -> Unit,
    onClose: () -> Unit,
    onEvent: (VariableEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoicePage(title = title, onClose = onClose, modifier = modifier) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            variableRows(variables = variables, onOpen = onOpen, onEvent = onEvent, section = section)
        }
        if (isResettable) ResetButton(onClick = { onEvent(VariableEvent.Reset) })
    }
}

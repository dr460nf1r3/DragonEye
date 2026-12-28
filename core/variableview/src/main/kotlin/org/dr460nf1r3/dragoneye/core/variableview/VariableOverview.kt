package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** All [variables] with their values. */
@Composable
internal fun VariableOverview(
    title: String,
    variables: StableList<ResolvedVariable>,
    section: SectionKey?,
    isResettable: Boolean,
    onOpen: (VariablePage) -> Unit,
    onEvent: (VariableEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoicePage(title = title, modifier = modifier) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            variableRows(variables = variables, onOpen = onOpen, onEvent = onEvent, section = section)
        }
        if (isResettable) {
            OutlinedButton(onClick = { onEvent(VariableEvent.Reset) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.variableview_reset))
            }
        }
    }
}

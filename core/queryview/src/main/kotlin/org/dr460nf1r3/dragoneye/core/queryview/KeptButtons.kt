package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The actions of a top bar that save the query and open the list of the queries. */
@Composable
public fun RowScope.KeptButtons(
    kept: KeptState,
    canSave: Boolean,
    onSave: (name: String) -> Unit,
    onOpenLog: () -> Unit,
) {
    SaveButton(isEnabled = canSave, isKnown = kept.savedNames::contains, onSave = onSave)
    BarButton(
        icon = Icons.drawable.ui_history,
        description = stringResource(R.string.queryview_open_log),
        onClick = onOpenLog,
    )
}

package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The actions of a top bar that save the query, after a [SaveQuestion], and open the list of the queries. */
@Composable
@ReadOnlyComposable
public fun keptActions(
    canSave: Boolean,
    onSave: () -> Unit,
    onOpenLog: () -> Unit,
): List<BarAction> =
    listOf(
        BarAction.Button(
            label = stringResource(R.string.queryview_save),
            icon = Icons.drawable.ui_save,
            onClick = onSave,
            isEnabled = canSave,
        ),
        BarAction.Button(stringResource(R.string.queryview_open_log), Icons.drawable.ui_history, onOpenLog),
    )

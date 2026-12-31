package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun ProfileTopBar(
    hasActions: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val edit = BarAction.Button(stringResource(R.string.settings_edit), Icons.drawable.ui_edit, onEdit)
    val delete = BarAction.Button(stringResource(R.string.settings_delete), Icons.drawable.ui_delete, onDelete)
    ScreenTopBar(
        title = null,
        modifier = modifier,
        onBack = onBack,
        actions = BarActions(if (hasActions) listOf(edit, delete) else emptyList()),
    )
}

@Composable
internal fun DeleteDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DeletionDialog(
        title = stringResource(R.string.settings_delete_title, name),
        text = stringResource(R.string.settings_delete_text),
        onDelete = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
        dismissLabel = stringResource(R.string.settings_keep),
    )
}

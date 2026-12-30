package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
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
    ScreenTopBar(title = null, modifier = modifier, onBack = onBack) {
        if (hasActions) {
            TopBarAction(icon = R.drawable.settings_edit, description = R.string.settings_edit, onClick = onEdit)
            TopBarAction(icon = Icons.drawable.ui_delete, description = R.string.settings_delete, onClick = onDelete)
        }
    }
}

@Composable
private fun TopBarAction(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(description))
    }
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

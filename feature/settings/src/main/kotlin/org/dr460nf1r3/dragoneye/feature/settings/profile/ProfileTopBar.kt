package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun ProfileTopBar(
    hasActions: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = {},
        navigationIcon = { onBack?.let { BackButton(it) } },
        actions = {
            if (hasActions) {
                TopBarAction(icon = R.drawable.settings_edit, description = R.string.settings_edit, onClick = onEdit)
                TopBarAction(
                    icon = R.drawable.settings_delete,
                    description = R.string.settings_delete,
                    onClick = onDelete,
                )
            }
        },
        modifier = modifier,
    )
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_delete_title, name)) },
        text = { Text(stringResource(R.string.settings_delete_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_delete_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_keep)) } },
        modifier = modifier,
    )
}

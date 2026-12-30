package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.feature.settings.R

private const val ROWS = 2

/** The rows below the heading of the section. */
@Composable
internal fun BackupSection(
    actions: BackupActions,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), modifier = modifier) {
        BackupRow(
            index = 0,
            icon = R.drawable.settings_backup_create,
            name = R.string.settings_backup_create,
            hint = R.string.settings_backup_create_hint,
            onClick = actions.onCreate,
        )
        BackupRow(
            index = 1,
            icon = R.drawable.settings_backup_restore,
            name = R.string.settings_restore,
            hint = R.string.settings_restore_hint,
            onClick = actions.onRestore,
        )
    }
}

@Composable
private fun BackupRow(
    index: Int,
    @DrawableRes icon: Int,
    @StringRes name: Int,
    @StringRes hint: Int,
    onClick: () -> Unit,
) {
    ListRow(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = ROWS),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        supportingContent = { Text(stringResource(hint)) },
    ) { Text(stringResource(name)) }
}

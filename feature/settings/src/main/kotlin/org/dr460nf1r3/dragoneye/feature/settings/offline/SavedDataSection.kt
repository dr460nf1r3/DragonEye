package org.dr460nf1r3.dragoneye.feature.settings.offline

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun SavedDataSwitch(
    data: SavedData,
    onChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        SwitchRow(
            name = stringResource(R.string.settings_offline_data),
            hint = stringResource(if (data.isOn) R.string.settings_offline_on else R.string.settings_offline_off),
            isOn = data.isOn,
            onChange = onChange,
        )
        if (data.hasDeletionFailed) ProblemText(R.string.settings_offline_not_deleted)
        if (data.isOldDataLeft) ProblemText(R.string.settings_offline_old_data)
        if (data.size > 0) {
            OutlinedButton(onClick = onDelete) {
                val size = Formatter.formatShortFileSize(LocalContext.current, data.size)
                Text(stringResource(R.string.settings_offline_delete, size))
            }
        }
    }
}

package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Runs the query, or stops it while it runs. */
@Composable
public fun RunButton(
    canRun: Boolean,
    isRunning: Boolean,
    onRun: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shared = modifier.heightIn(min = ConnectedButtonHeight)
    if (isRunning) {
        FilledTonalButton(onStop, shared) {
            ButtonContent(icon = R.drawable.queryview_stop, label = R.string.queryview_stop)
        }
    } else {
        Button(onClick = onRun, modifier = shared, enabled = canRun) {
            ButtonContent(icon = R.drawable.queryview_run, label = R.string.queryview_run)
        }
    }
}

@Composable
private fun RowScope.ButtonContent(
    icon: Int,
    label: Int,
) {
    Icon(painterResource(icon), contentDescription = null)
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLargeEmphasized,
        modifier = Modifier.align(Alignment.CenterVertically).padding(start = MaterialTheme.spacing.iconGap),
    )
}

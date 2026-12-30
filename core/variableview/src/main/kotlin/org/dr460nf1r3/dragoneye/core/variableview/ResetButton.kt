package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Back to the values that the dashboard has in Grafana. */
@Composable
public fun ResetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Text(stringResource(R.string.variableview_reset))
    }
}

/** The same in the title of a page of a sheet. */
@Composable
internal fun ResetAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier) { Text(stringResource(R.string.variableview_reset)) }
}

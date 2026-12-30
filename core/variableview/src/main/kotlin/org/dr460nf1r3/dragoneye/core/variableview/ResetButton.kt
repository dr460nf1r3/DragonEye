package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.BarTextButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton

/** Back to the values that the dashboard has in Grafana. */
@Composable
public fun ResetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecondButton(stringResource(R.string.variableview_reset), onClick, modifier.fillMaxWidth())
}

/** The same in the title of a page of a sheet. */
@Composable
internal fun ResetAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BarTextButton(stringResource(R.string.variableview_reset), onClick, modifier)
}

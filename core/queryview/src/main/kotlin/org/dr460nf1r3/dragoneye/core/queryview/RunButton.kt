package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight

/** Runs the query, or stops it while it runs. If it [isLive], the stop is the main action. */
@Composable
public fun RunButton(
    canRun: Boolean,
    isRunning: Boolean,
    onRun: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    isLive: Boolean = false,
) {
    val shared = modifier.heightIn(min = ConnectedButtonHeight)
    if (isLive) {
        FirstButton(
            text = stringResource(R.string.queryview_stop),
            onClick = onStop,
            modifier = shared,
            icon = R.drawable.queryview_stop,
        )
    } else if (isRunning) {
        SecondButton(
            text = stringResource(R.string.queryview_stop),
            onClick = onStop,
            modifier = shared,
            icon = R.drawable.queryview_stop,
        )
    } else {
        FirstButton(
            text = stringResource(R.string.queryview_run),
            onClick = onRun,
            modifier = shared,
            isEnabled = canRun,
            icon = R.drawable.queryview_run,
        )
    }
}

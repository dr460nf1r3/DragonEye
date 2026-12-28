package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

/** Fills the screen of a feature that needs something that the profile does not have, and leads to the settings. */
@Composable
public fun MissingSetup(
    @StringRes title: Int,
    @StringRes explanation: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(title = stringResource(title), explanation = stringResource(explanation), modifier = modifier) {
        Button(onOpenSettings) { Text(stringResource(R.string.ui_open_settings)) }
    }
}

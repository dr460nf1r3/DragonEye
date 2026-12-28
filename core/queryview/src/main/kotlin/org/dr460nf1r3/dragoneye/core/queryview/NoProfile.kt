package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState

/** The [hint] says what the screen needs a profile for. */
@Composable
public fun NoProfile(
    hint: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.queryview_no_profile),
        explanation = hint,
        modifier = modifier,
    ) {
        Button(onOpenSettings) { Text(stringResource(R.string.queryview_open_settings)) }
    }
}

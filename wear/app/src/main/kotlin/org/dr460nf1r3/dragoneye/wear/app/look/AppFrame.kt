package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.AppScaffold

/** What stays while the screens change, for example the clock. */
@Composable
internal fun AppFrame(content: @Composable () -> Unit) {
    AppScaffold { content() }
}

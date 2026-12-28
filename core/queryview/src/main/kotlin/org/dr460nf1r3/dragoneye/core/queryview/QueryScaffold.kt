package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.layout.SmallTopBar

/** The frame of a screen with an editor, which stays above the keyboard. The [notice] is about a query of the phone. */
@Composable
public fun QueryScaffold(
    title: String,
    /** Null for a screen of the navigation bar. */
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    notice: KeptNotice?,
    onForgetNotice: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = { SmallTopBar(onBack = onBack, actions = actions, title = { Text(title) }) },
        snackbarHost = { KeptMessage(notice, onForgetNotice) },
        modifier = modifier.imePadding(),
        content = content,
    )
}

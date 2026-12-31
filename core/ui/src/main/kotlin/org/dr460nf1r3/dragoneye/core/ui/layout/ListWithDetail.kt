package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection

/** In a wide window, the [detail] floats next to the [list] and starts where the list does. */
@Composable
public fun ListWithDetail(
    insets: PaddingValues,
    detail: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    list: @Composable (PaddingValues) -> Unit,
) {
    val direction = LocalLayoutDirection.current
    val withoutEnd =
        PaddingValues(
            start = insets.calculateStartPadding(direction),
            top = insets.calculateTopPadding(),
            bottom = insets.calculateBottomPadding(),
        )
    Row(modifier) {
        Box(Modifier.weight(1f)) { list(if (detail == null) insets else withoutEnd) }
        detail?.let { SidePane(insets, content = it) }
    }
}

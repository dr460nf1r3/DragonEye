package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val DETAIL_WIDTH = 400.dp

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
        detail?.let { DetailPane(insets, content = it) }
    }
}

@Composable
private fun DetailPane(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val margin =
        PaddingValues(
            top = insets.calculateTopPadding() + spacing.contentTop,
            end = insets.calculateEndPadding(LocalLayoutDirection.current) + spacing.screenMargin,
            bottom = insets.calculateBottomPadding() + spacing.screenMargin,
        )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.padding(margin).width(DETAIL_WIDTH).fillMaxHeight(),
    ) {
        Box(Modifier.padding(top = spacing.sheetMargin)) { content() }
    }
}

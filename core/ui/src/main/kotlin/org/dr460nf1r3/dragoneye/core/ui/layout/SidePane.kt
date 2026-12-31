package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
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

private val WIDTH = 400.dp

/** Floats at the end of a wide window. The [content] is a page of a sheet, for example a [ChoicePage]. */
@Composable
public fun SidePane(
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
        modifier = modifier.padding(margin).width(WIDTH).fillMaxHeight(),
    ) {
        Box(Modifier.padding(top = spacing.sheetMargin)) { content() }
    }
}

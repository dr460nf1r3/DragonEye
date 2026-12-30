package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The scrolling content of a form or of another screen without a list. It ends at the top bar, because Compose would
 * otherwise scroll a focused field behind it. At the bottom it continues behind the navigation bar of Android. Content
 * that [isInColumns] has its own columns and uses the full width.
 */
@Composable
public fun ScreenColumn(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    gap: Dp = MaterialTheme.spacing.partGap,
    isInColumns: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    VisibleSizes {
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier =
                modifier
                    .then(if (isInColumns) Modifier else Modifier.readableWidth())
                    .fillMaxSize()
                    .padding(top = insets.calculateTopPadding())
                    .consumeWindowInsets(insets)
                    .belowBar(scroll)
                    .verticalScroll(scroll)
                    .padding(screenPadding(insets)),
            content = content,
        )
    }
}

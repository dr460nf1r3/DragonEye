package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The scrolling content below a top bar. It ends at the bar, because Compose would otherwise scroll a focused field
 * behind it. At the bottom it continues behind the navigation bar of Android.
 */
@Composable
internal fun ScreenColumn(
    insets: PaddingValues,
    spacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier =
            modifier
                .fillMaxSize()
                .padding(top = insets.calculateTopPadding())
                .consumeWindowInsets(insets)
                .verticalScroll(rememberScrollState())
                .padding(bottom = insets.calculateBottomPadding())
                .padding(16.dp),
        content = content,
    )
}

package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The scrolling content of a sheet. The handle of the sheet has the space above it. */
@Composable
public fun SheetColumn(
    modifier: Modifier = Modifier,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    val margin = MaterialTheme.spacing.sheetMargin
    VisibleSizes {
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier =
                modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = margin, end = margin, bottom = margin),
            content = content,
        )
    }
}

/** The same as [SheetColumn] for a list without a small limit, because only the visible items exist. */
@Composable
public fun SheetList(
    modifier: Modifier = Modifier,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: LazyListScope.() -> Unit,
) {
    val margin = MaterialTheme.spacing.sheetMargin
    VisibleSizes {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(gap),
            contentPadding = PaddingValues(start = margin, end = margin, bottom = margin),
            modifier = modifier.fillMaxWidth().imePadding(),
            content = content,
        )
    }
}

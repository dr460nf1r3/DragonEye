package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A chip is never wider, so a part of the next one shows that the row scrolls. */
internal val MAX_CHIP_WIDTH = 280.dp

@Composable
internal fun ChipRow(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    chips: LazyListScope.() -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = contentPadding,
        modifier = modifier,
        content = chips,
    )
}

@Composable
internal fun ChipLabel(text: String) {
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

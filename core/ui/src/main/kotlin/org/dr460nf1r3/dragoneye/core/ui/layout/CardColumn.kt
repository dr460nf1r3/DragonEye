package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The content of a surface with a colour of its own, for example the large area at the top of a screen. A neutral card
 * is a [ContentCard]. The [gap] is `itemGap` for elements that are alike.
 */
@Composable
public fun CardColumn(
    modifier: Modifier = Modifier,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = modifier.padding(MaterialTheme.spacing.cardPadding),
        content = content,
    )
}

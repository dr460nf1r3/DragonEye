package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Chips or buttons that wrap to the next row, with the same visible gap in both directions. */
@Composable
public fun ChipRow(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable FlowRowScope.() -> Unit,
) {
    val gap = MaterialTheme.spacing.chipGap
    VisibleSizes {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap, horizontalAlignment),
            verticalArrangement = Arrangement.spacedBy(gap),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            content = content,
        )
    }
}

/**
 * Material reserves 48 dp of space for a chip of 32 dp, which makes each gap around it larger. Without this space the
 * chip still reacts to a touch in an area of 48 dp, because Compose extends the area of each small clickable element.
 */
@Composable
public fun VisibleSizes(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified, content = content)
}

/** Two controls at both ends of a line. With a large font they are below each other, with the gap of the chips. */
@Composable
public fun SpreadRow(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    VisibleSizes {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = modifier.fillMaxWidth(),
            content = content,
        )
    }
}

/** A chip in a row that scrolls is never wider, so a part of the next one shows that there is more. */
public val MaxChipWidth: Dp = 280.dp

/** Chips in one row that scrolls behind the margin of the screen. */
@Composable
public fun ScrollingChipRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = MaterialTheme.spacing.screenMargin),
    chips: LazyListScope.() -> Unit,
) {
    VisibleSizes {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = contentPadding,
            modifier = modifier,
            content = chips,
        )
    }
}

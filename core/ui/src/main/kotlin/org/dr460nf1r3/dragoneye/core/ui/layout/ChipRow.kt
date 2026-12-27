package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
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

/**
 * Chips or buttons that wrap to the next row, with the same visible gap in both directions. With
 * [Arrangement.SpaceBetween] they are at both ends of a line, and below each other with a large font.
 */
@Composable
public fun ChipRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
    content: @Composable FlowRowScope.() -> Unit,
) {
    VisibleSizes {
        FlowRow(
            horizontalArrangement = horizontalArrangement,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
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

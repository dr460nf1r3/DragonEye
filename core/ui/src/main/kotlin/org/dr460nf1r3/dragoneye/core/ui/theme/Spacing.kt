package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The space between elements and around them. Section 5.2 of the specification says when to use which role. */
@Immutable
@ConsistentCopyVisibility
public data class Spacing internal constructor(
    /** From the edge of the window or of a pane to the content, and from the last content to the bottom edge. */
    public val screenMargin: Dp,
    /** From the edge of a sheet to its content. */
    public val sheetMargin: Dp = 24.dp,
    /** What the top bar of Material already has between its edge and the last action. */
    public val barInset: Dp = 4.dp,
    /** From the top bar to the first content. */
    public val contentTop: Dp = 8.dp,
    /** Between two sections. A section is a heading with its content. */
    public val sectionGap: Dp = 24.dp,
    /** Between a heading and its content. */
    public val headingGap: Dp = 8.dp,
    /** Between two cards, in both directions. */
    public val cardGap: Dp = 8.dp,
    /** From the edge of a card to its content, on all sides. */
    public val cardPadding: Dp = 16.dp,
    /** Between two elements of a section or a card that are below each other. */
    public val itemGap: Dp = 8.dp,
    /** Between two parts of a card, a form or a sheet that are not alike, for example a field and a button. */
    public val partGap: Dp = 16.dp,
    /** Between two lines of text that belong together. */
    public val lineGap: Dp = 4.dp,
    /** Between a status mark and its text. The rows of Material have the same gap. */
    public val markGap: Dp = 12.dp,
    /** Between an icon and its text. */
    public val iconGap: Dp = 8.dp,
    /** Between two chips or two buttons, in both directions. */
    public val chipGap: Dp = 8.dp,
    /** From the start and the end of a chip to its text. */
    public val chipPadding: Dp = 12.dp,
) {
    public companion object {
        /** Also for a drawing that has no window, for example a widget. */
        public val Compact: Spacing = Spacing(screenMargin = 16.dp)
        internal val Wide = Spacing(screenMargin = 24.dp)
    }
}

/** The spacing of the app, which only depends on the width of the window. */
public val MaterialTheme.spacing: Spacing
    @Composable @ReadOnlyComposable
    get() = if (LocalWindowInfo.current.containerDpSize.width < WindowWidth.Medium) Spacing.Compact else Spacing.Wide

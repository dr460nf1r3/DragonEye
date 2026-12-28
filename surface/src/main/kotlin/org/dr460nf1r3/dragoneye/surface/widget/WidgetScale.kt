package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.Spacing

/** Glance has its own modifiers. This is the one place that takes them from the scales of the app. */
internal object WidgetScale {
    /** The width of a window does not matter, because a widget is always small. */
    val spacing = Spacing.Compact

    val markSize = 24.dp
    val smallMarkSize = 12.dp

    /** The smallest card with the full padding. */
    val card = DpSize(width = 180.dp, height = 130.dp)

    /** Two cells of a phone in landscape are as high. A lower widget is a row: the value and at most one text. */
    val lowCard = DpSize(width = 180.dp, height = 110.dp)

    /** The smallest size of the metadata of all widgets. */
    val smallest = DpSize(width = 110.dp, height = 48.dp)

    /**
     * The sizes with an own layout. Android takes the nearest one that is not larger than the widget. A step in the
     * height is there as soon as one more part has space.
     */
    val sizes =
        setOf(
            smallest,
            DpSize(width = 110.dp, height = 64.dp),
            DpSize(width = 110.dp, height = 96.dp),
            DpSize(width = 180.dp, height = 48.dp),
            DpSize(width = 180.dp, height = 64.dp),
            lowCard,
            card,
            DpSize(width = 180.dp, height = 170.dp),
            DpSize(width = 180.dp, height = 220.dp),
            DpSize(width = 250.dp, height = 170.dp),
            DpSize(width = 250.dp, height = 200.dp),
            DpSize(width = 250.dp, height = 300.dp),
        )
}

package org.dr460nf1r3.dragoneye.core.look

import androidx.compose.ui.graphics.Color

/** The colours of one meaning: a mark with its icon, and an area that can have a text and the mark on it. */
public data class SeverityColors(
    val mark: Color,
    val onMark: Color,
    val container: Color,
    val onContainer: Color,
)

internal fun SeverityColors.harmonizedWith(
    anchor: Color,
    area: Color,
): SeverityColors =
    SeverityColors(
        mark = mark.harmonizedWith(anchor),
        onMark = onMark,
        container = container.harmonizedWith(area),
        onContainer = onContainer.harmonizedWith(area),
    )

/** The mark stays different from an element in the [anchor] colour, and the container from an [area] of the theme. */
internal fun SeverityColors.keptApartFrom(
    anchor: Color,
    area: Color,
): SeverityColors =
    SeverityColors(
        mark = mark.keptApartFrom(anchor),
        onMark = onMark,
        container = container.keptApartFrom(area),
        onContainer = onContainer.keptApartFrom(area),
    )

internal val LightGreen =
    SeverityColors(
        mark = Color(0xFF2B7A38),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFB4F1B4),
        onContainer = Color(0xFF00531B),
    )

internal val DarkGreen =
    SeverityColors(
        mark = Color(0xFF7FD98A),
        onMark = Color(0xFF00390F),
        container = Color(0xFF00531B),
        onContainer = Color(0xFFB4F1B4),
    )

internal val LightBlue =
    SeverityColors(
        mark = Color(0xFF1B62A8),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFCFE5FF),
        onContainer = Color(0xFF004A76),
    )

internal val DarkBlue =
    SeverityColors(
        mark = Color(0xFF8CC4FF),
        onMark = Color(0xFF003354),
        container = Color(0xFF004A76),
        onContainer = Color(0xFFCFE5FF),
    )

internal val LightAmber =
    SeverityColors(
        mark = Color(0xFFB06F00),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFFFDEA6),
        onContainer = Color(0xFF5E4200),
    )

internal val DarkAmber =
    SeverityColors(
        mark = Color(0xFFFFC52E),
        onMark = Color(0xFF422C00),
        container = Color(0xFF5E4200),
        onContainer = Color(0xFFFFDEA6),
    )

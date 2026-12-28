package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLayoutDirection

/** For a list below an element that already has the top inset. */
@Composable
@ReadOnlyComposable
internal fun PaddingValues.withoutTop(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding(),
    )
}

/** For the items of a list with rows that scroll behind the margin. */
@Composable
@ReadOnlyComposable
internal fun PaddingValues.sides(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(start = calculateStartPadding(direction), end = calculateEndPadding(direction))
}

/** The other part of [sides]. */
internal fun PaddingValues.ends(): PaddingValues =
    PaddingValues(top = calculateTopPadding(), bottom = calculateBottomPadding())

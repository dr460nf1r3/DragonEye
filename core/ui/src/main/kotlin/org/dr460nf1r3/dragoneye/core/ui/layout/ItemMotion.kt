package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/** The item appears, disappears and moves with the motion scheme. The [scope] is the one of the item. */
@Composable
@ReadOnlyComposable
public fun Modifier.itemMotion(scope: LazyItemScope): Modifier =
    withMotion { fade, move -> with(scope) { animateItem(fade, move, fade) } }

/** The same in a grid. */
@Composable
@ReadOnlyComposable
public fun Modifier.itemMotion(scope: LazyGridItemScope): Modifier =
    withMotion { fade, move -> with(scope) { animateItem(fade, move, fade) } }

/** The same in a staggered grid. */
@Composable
@ReadOnlyComposable
public fun Modifier.itemMotion(scope: LazyStaggeredGridItemScope): Modifier =
    withMotion { fade, move -> with(scope) { animateItem(fade, move, fade) } }

@Composable
@ReadOnlyComposable
private fun Modifier.withMotion(
    animate: Modifier.(fade: FiniteAnimationSpec<Float>, move: FiniteAnimationSpec<IntOffset>) -> Modifier,
): Modifier = animate(MaterialTheme.motionScheme.defaultEffectsSpec(), MaterialTheme.motionScheme.defaultSpatialSpec())

package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier

/** The item appears, disappears and moves with the motion scheme. The [scope] is the one of the item. */
@Composable
@ReadOnlyComposable
public fun Modifier.itemMotion(scope: LazyItemScope): Modifier {
    val motion = MaterialTheme.motionScheme
    return with(scope) {
        animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
    }
}

/** The same in a grid. */
@Composable
@ReadOnlyComposable
public fun Modifier.itemMotion(scope: LazyGridItemScope): Modifier {
    val motion = MaterialTheme.motionScheme
    return with(scope) {
        animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
    }
}

package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import org.dr460nf1r3.dragoneye.core.ui.theme.rememberIsMotionRemoved

/** Marks the shared parts of a screen. Without a transition, as in a preview, the modifiers do nothing. */
@Stable
public class SharedElements(
    private val transition: SharedTransitionScope,
    private val visibility: AnimatedVisibilityScope,
) {
    @Composable
    internal fun Modifier.boundsOf(key: Any): Modifier {
        val motion = MaterialTheme.motionScheme
        return with(transition) {
            sharedBounds(
                sharedContentState = rememberSharedContentState(key),
                animatedVisibilityScope = visibility,
                boundsTransform = { _, _ -> motion.slowSpatialSpec() },
            )
        }
    }
}

/** The part of a screen that becomes the part of another screen with an equal [key]. */
@Composable
public fun Modifier.sharedWith(
    elements: SharedElements?,
    key: Any,
): Modifier = if (elements == null) this else with(elements) { boundsOf(key) }

/** Only for an entry of the navigation, whose movement also follows the gesture for back. */
@Composable
public fun rememberSharedElements(transition: SharedTransitionScope): SharedElements? {
    val visibility = LocalNavAnimatedContentScope.current
    val isMotionRemoved = rememberIsMotionRemoved()
    return remember(transition, visibility, isMotionRemoved) {
        if (isMotionRemoved) null else SharedElements(transition, visibility)
    }
}

/** An item of the list cannot become the detail while the list stays visible next to it. */
@Composable
@ReadOnlyComposable
public fun SharedElements?.unlessNextToEachOther(): SharedElements? =
    takeIf { LocalListDetailSceneScope.current == null }

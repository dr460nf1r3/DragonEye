package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier

/** Marks the shared parts of a screen. Without a transition, as in a preview, the modifiers do nothing. */
@Stable
internal class SharedElements(
    private val transition: SharedTransitionScope,
    private val visibility: AnimatedVisibilityScope,
) {
    @Composable
    fun Modifier.boundsOf(key: SharedKey): Modifier {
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

@Composable
internal fun Modifier.sharedWith(
    elements: SharedElements?,
    key: SharedKey,
): Modifier = if (elements == null) this else with(elements) { boundsOf(key) }

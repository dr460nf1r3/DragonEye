package org.dr460nf1r3.dragoneye.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset

private const val SHIFT_SHARE = 4
private const val PEEK_SCALE = 0.92f

/** The movement between two screens. Without movement, one screen fades into the other one. */
internal class ScreenTransitions(
    private val isMotionRemoved: Boolean,
    private val move: FiniteAnimationSpec<IntOffset>,
    private val scale: FiniteAnimationSpec<Float>,
    private val fade: FiniteAnimationSpec<Float>,
) {
    fun forward(): ContentTransform = slide(direction = 1)

    fun back(): ContentTransform = slide(direction = -1)

    /** The finger controls the progress. The screen before comes closer while the current one shrinks away. */
    fun predictiveBack(): ContentTransform =
        if (isMotionRemoved) {
            crossfade()
        } else {
            scaleIn(scale, PEEK_SCALE) + fadeIn(fade) togetherWith
                scaleOut(scale, PEEK_SCALE) + slideOutHorizontally(move) { it / SHIFT_SHARE } + fadeOut(fade)
        }

    private fun slide(direction: Int): ContentTransform =
        if (isMotionRemoved) {
            crossfade()
        } else {
            slideInHorizontally(move) { direction * it / SHIFT_SHARE } + fadeIn(fade) togetherWith
                slideOutHorizontally(move) { -direction * it / SHIFT_SHARE } + fadeOut(fade)
        }

    private fun crossfade(): ContentTransform = fadeIn(fade) togetherWith fadeOut(fade)
}

@Composable
internal fun screenTransitions(isMotionRemoved: Boolean): ScreenTransitions {
    val motion = MaterialTheme.motionScheme
    return ScreenTransitions(
        isMotionRemoved = isMotionRemoved,
        move = motion.slowSpatialSpec(),
        scale = motion.slowSpatialSpec(),
        fade = motion.slowEffectsSpec(),
    )
}

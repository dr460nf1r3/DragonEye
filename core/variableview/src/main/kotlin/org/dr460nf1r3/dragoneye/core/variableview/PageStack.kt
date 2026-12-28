package org.dr460nf1r3.dragoneye.core.variableview

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

// A part of the width is sufficient to show the direction.
private const val WAY = 4

/**
 * Shows the last one of the [pages] in a sheet. The page before it follows the gesture for back. The [key] is the same
 * for pages between which the content does not move.
 */
@Composable
internal fun <T> PageStack(
    pages: StableList<T>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    key: (T) -> Any? = { it },
    content: @Composable (T) -> Unit,
) {
    val shown = remember { SeekableTransitionState<List<T>>(pages) }
    LaunchedEffect(pages) { shown.animateTo(pages) }
    FollowBack(pages, shown, onBack)
    rememberTransition(shown, label = "pages of a sheet").AnimatedContent(
        transitionSpec = pageMotion(),
        contentKey = { stack -> stack.lastOrNull()?.let(key) },
        modifier = modifier,
    ) { stack -> stack.lastOrNull()?.let { content(it) } }
}

@Composable
private fun <T> FollowBack(
    pages: StableList<T>,
    shown: SeekableTransitionState<List<T>>,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentPages by rememberUpdatedState(pages)
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = pages.size > 1) { events ->
        currentCoroutineContext().job.invokeOnCompletion { cancellation ->
            if (cancellation != null) scope.launch { shown.animateTo(currentPages) }
        }
        events.collect { shown.seekTo(it.progress, targetState = currentPages.dropLast(1)) }
        currentOnBack()
    }
}

// The next page comes from the end, and the one before it from the start.
@Composable
@ReadOnlyComposable
private fun <T> pageMotion(): AnimatedContentTransitionScope<List<T>>.() -> ContentTransform {
    val motion = MaterialTheme.motionScheme
    val place = motion.defaultSpatialSpec<IntOffset>()
    val size = motion.defaultSpatialSpec<IntSize>()
    val alpha = motion.defaultEffectsSpec<Float>()
    return {
        val sign = if (targetState.size >= initialState.size) 1 else -1
        val enter = slideInHorizontally(place) { it / WAY * sign } + fadeIn(alpha)
        val exit = slideOutHorizontally(place) { -it / WAY * sign } + fadeOut(alpha)
        enter togetherWith exit using SizeTransform { _, _ -> size }
    }
}

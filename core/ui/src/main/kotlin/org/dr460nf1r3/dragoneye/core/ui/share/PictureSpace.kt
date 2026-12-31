package org.dr460nf1r3.dragoneye.core.ui.share

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp

// A canvas of Android has at most 8192 pixels on a side, and a larger bitmap can take the memory of the app.
private val MOST_WIDTH = 1_600.dp
private val MOST_HEIGHT = 3_000.dp
private const val MOST_AREA = 2_400_000f

internal val PICTURE_START = DpSize(width = 480.dp, height = 320.dp)

/**
 * The space that a picture gives its content. Nobody can scroll a picture, so what has more rows or columns than fit
 * says so with [PictureNeeds], and the picture grows until all of them are there.
 */
@Stable
internal class PictureSpace {
    private val needs = mutableMapOf<Any, () -> DpSize>()
    private val running = mutableStateSetOf<Any>()

    var size: DpSize by mutableStateOf(PICTURE_START)
        private set

    /** True if the picture has its largest size and still not all of the content. */
    var isCut: Boolean by mutableStateOf(false)
        private set

    val isWaiting: Boolean get() = running.isNotEmpty()

    fun setNeed(
        key: Any,
        missing: (() -> DpSize)?,
    ) {
        if (missing == null) needs -= key else needs[key] = missing
    }

    fun setRunning(
        key: Any,
        isRunning: Boolean,
    ) {
        if (isRunning) running.add(key) else running.remove(key)
    }

    /** False if the content has all it needs or cannot get more. */
    fun grow(): Boolean {
        val missing = needs.values.map { it() }
        val width = size.width + (missing.maxOfOrNull { it.width } ?: 0.dp).coerceAtLeast(0.dp)
        val height = size.height + (missing.maxOfOrNull { it.height } ?: 0.dp).coerceAtLeast(0.dp)
        val possibleWidth = width.coerceAtMost(minOf(a = MOST_WIDTH, b = (MOST_AREA / size.height.value).dp))
        val possibleHeight = height.coerceAtMost(minOf(a = MOST_HEIGHT, b = (MOST_AREA / possibleWidth.value).dp))
        val next = DpSize(width = possibleWidth, height = possibleHeight)
        val isTooLarge = width > next.width || height > next.height
        val hasChanged = next != size || isTooLarge != isCut
        size = next
        isCut = isTooLarge
        return hasChanged
    }
}

/** Null on the screen, where the user can scroll. */
internal val LocalPictureSpace: ProvidableCompositionLocal<PictureSpace?> = staticCompositionLocalOf { null }

/** True for a picture, which has no gestures and has to show everything. */
public val isInPicture: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalPictureSpace.current != null

/** Says how much more space the content needs, which can be nothing or less. */
@Composable
public fun PictureNeeds(missing: Density.() -> DpSize) {
    val space = LocalPictureSpace.current
    if (space != null) {
        val density = LocalDensity.current
        val key = remember { Any() }
        SideEffect { space.setNeed(key) { density.missing() } }
        DisposableEffect(key1 = space, key2 = key) { onDispose { space.setNeed(key, null) } }
    }
}

/** The same for a list, which does not know the height of the rows that it does not show. */
@Composable
public fun PictureNeedsAll(list: LazyListState) {
    PictureNeeds { DpSize(width = 0.dp, height = list.missingLength().toDp()) }
}

/** Keeps the picture waiting for a result while [isRunning]. */
@Composable
public fun PictureAwaits(isRunning: Boolean) {
    val space = LocalPictureSpace.current
    if (space != null) {
        val key = remember { Any() }
        SideEffect { space.setRunning(key, isRunning) }
        DisposableEffect(key1 = space, key2 = key) { onDispose { space.setRunning(key, false) } }
    }
}

private fun LazyListState.missingLength(): Int {
    val layout = layoutInfo
    val shown = layout.visibleItemsInfo
    val last = shown.lastOrNull() ?: return 0
    val beyondEdge = last.offset + last.size - layout.viewportEndOffset
    val others = layout.totalItemsCount - 1 - last.index
    val average = shown.sumOf { it.size } / shown.size + layout.mainAxisItemSpacing
    return beyondEdge + others * average
}

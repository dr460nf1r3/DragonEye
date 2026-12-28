package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.DiagramLoading

private val NARROWEST_BAR = 1.dp

/** The first rows that have space, without gestures. The [rowsModifier] is for the rows when they exist. */
@Composable
internal fun SmallFlameGraph(
    scene: FlameScene,
    modifier: Modifier = Modifier,
    rowsModifier: Modifier = Modifier,
) {
    val pen = rememberFlamePen(scene, FlameLook())
    BoxWithConstraints(modifier) {
        val count = (maxHeight / pen.rowHeight).toInt()
        val rows = rememberBars(scene, focus = null, width = maxWidth)
        if (rows == null) {
            DiagramLoading()
        } else {
            Column(rowsModifier.fillMaxSize()) { rows.take(count).forEach { FlameRow(StableList(it), pen) } }
        }
    }
}

/** All rows of a profile. Only the visible ones are drawn. */
@Composable
internal fun FlameRows(
    scene: FlameScene,
    look: FlameLook,
    onSelect: (Int?) -> Unit,
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val pen = rememberFlamePen(scene, look)
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(modifier) {
        val rows = rememberBars(scene, look.focus, maxWidth)
        if (rows == null) {
            DiagramLoading()
        } else {
            LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                items(rows) { row ->
                    FlameRow(
                        row = StableList(row),
                        pen = pen,
                        modifier =
                            Modifier.onTouch { place ->
                                val call = row.nearestCall(place)
                                if (call != look.selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(call)
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun FlameRow(
    row: StableList<FlameBar>,
    pen: FlamePen,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier
            .fillMaxWidth()
            .height(pen.rowHeight)
            .drawBehind { with(pen) { draw(row) } },
    )
}

@Composable
private fun Modifier.onTouch(onTouch: (Float) -> Unit): Modifier {
    val current by rememberUpdatedState(onTouch)
    return pointerInput(Unit) { detectTapGestures { current(it.x) } }
}

// The last rows stay while the next ones are not ready.
@Composable
private fun rememberBars(
    scene: FlameScene,
    focus: Int?,
    width: Dp,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): List<List<FlameBar>>? {
    val density = LocalDensity.current
    val place = Triple(focus, width, density)
    val bars by produceState<List<List<FlameBar>>?>(initialValue = null, scene, place) {
        value =
            withContext(dispatcher) {
                with(density) { scene.profile.bars(focus = focus, width = width.toPx(), least = NARROWEST_BAR.toPx()) }
            }
    }
    return bars
}

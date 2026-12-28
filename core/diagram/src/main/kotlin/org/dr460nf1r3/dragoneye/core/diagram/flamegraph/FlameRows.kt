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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

/** The first rows that have space, without gestures. The [rowsModifier] is for the rows when they exist. */
@Composable
internal fun SmallFlameGraph(
    scene: FlameScene,
    modifier: Modifier = Modifier,
    rowsModifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val view = rememberFlameView(scene, FlameChoice(), maxWidth)
        if (view == null) {
            CalculatingPanel()
        } else {
            val pen = rememberFlamePen(view, FlameColors.PACKAGE)
            val count = (maxHeight / pen.rowHeight).toInt()
            Column(rowsModifier.fillMaxSize()) { view.rows.take(count).forEach { FlameRow(StableList(it), pen) } }
        }
    }
}

/** All rows of a profile. Only the visible ones are drawn. */
@Composable
internal fun FlameRows(
    view: FlameView,
    colors: FlameColors,
    onSelect: (ChosenCall?) -> Unit,
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val pen = rememberFlamePen(view, colors)
    val haptics = LocalHapticFeedback.current
    LazyColumn(state = state, modifier = modifier.fillMaxSize()) {
        items(view.rows) { row ->
            FlameRow(
                row = StableList(row),
                pen = pen,
                modifier =
                    Modifier.onTouch { place ->
                        val call = row.nearestCall(place)
                        if (call != view.selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(call?.let(view.scene::chosen))
                    },
            )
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
            .drawWithCache {
                val bars = with(pen) { drawn(row) }
                onDrawBehind { bars.forEach(::drawBar) }
            },
    )
}

@Composable
private fun Modifier.onTouch(onTouch: (Float) -> Unit): Modifier {
    val current by rememberUpdatedState(onTouch)
    return pointerInput(Unit) { detectTapGestures { current(it.x) } }
}

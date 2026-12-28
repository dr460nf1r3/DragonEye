package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.AppearingCard
import org.dr460nf1r3.dragoneye.core.diagram.card.LoseMissing
import org.dr460nf1r3.dragoneye.core.diagram.card.LostNotice
import org.dr460nf1r3.dragoneye.core.diagram.card.Selection
import org.dr460nf1r3.dragoneye.core.diagram.card.rememberIsScreenRead
import org.dr460nf1r3.dragoneye.core.diagram.card.rememberSelection
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A plane for a whole screen, with its gestures, the facts of a selected element, and all elements as a list. */
@Composable
internal fun LargeDiagram(
    scene: DiagramScene,
    description: String,
    modifier: Modifier = Modifier,
    state: PlaneState = rememberPlaneState(scene),
) {
    val isRead = rememberIsScreenRead()
    var isList by rememberSaveable { mutableStateOf(isRead) }
    val selection = rememberSelection()
    val item = selection.identity.firstOrNull()?.let(scene.byId::get)
    LoseMissing(selection, isFound = item != null)
    val control = rememberPlaneControl(state)
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier.fillMaxSize(),
    ) {
        ChipRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            ConnectedChoice(options = listOf(false, true), chosen = isList, onChoose = { isList = it }) {
                stringResource(if (it) R.string.diagram_list else R.string.diagram_plane)
            }
            if (!isList) {
                TextButton(
                    onClick = { control.perform(PlaneCommand.SHOW_ALL) },
                    enabled = state.isMoved,
                ) { Text(stringResource(R.string.diagram_show_all)) }
            }
        }
        if (isList) {
            PlaneItemList(
                items = StableList(scene.listed),
                onOpen = { opened ->
                    selection.choose(opened)
                    isList = false
                    control.visit(opened.area)
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            SelectablePlane(
                scene = scene,
                state = state,
                selected = item,
                onSelect = selection::choose,
                modifier = Modifier.weight(1f).planeCommands(control, description),
                control = control,
            )
            selection.lost?.let { LostNotice(it) }
            AppearingCard(item) { PlaneItemCard(it) }
        }
    }
}

@Composable
private fun SelectablePlane(
    scene: DiagramScene,
    state: PlaneState,
    control: PlaneControl,
    selected: PlaneItem?,
    onSelect: (PlaneItem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    DiagramPlane(
        scene = scene,
        state = state,
        selected = selected?.id,
        modifier =
            modifier.fillMaxWidth().planeGestures(control) { touch ->
                val item = scene.items.itemAt(touch, state.place)
                if (item != null && item.id != selected?.id) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
                onSelect(item)
            },
    )
}

private fun Selection.choose(item: PlaneItem?) {
    if (item == null) clear() else choose(listOf(item.id), item.title)
}

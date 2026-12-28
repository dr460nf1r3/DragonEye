package org.dr460nf1r3.dragoneye.core.diagram.plane

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val CARD_SHARE = 0.4f

/** A plane for a whole screen, with its gestures, the facts of a selected element, and all elements as a list. */
@Composable
internal fun LargeDiagram(
    scene: DiagramScene,
    description: String,
    modifier: Modifier = Modifier,
    state: PlaneState = rememberPlaneState(),
) {
    val isRead = rememberIsScreenRead()
    var isList by rememberSaveable { mutableStateOf(isRead) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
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
                    enabled = state.view != state.window.fit,
                ) { Text(stringResource(R.string.diagram_show_all)) }
            }
        }
        if (isList) {
            PlaneItemList(
                items = StableList(scene.listed),
                onOpen = { item ->
                    selected = item.id
                    isList = false
                    control.visit(item.area)
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            SelectablePlane(
                scene = scene,
                state = state,
                selected = selected,
                onSelect = { selected = it },
                modifier = Modifier.weight(1f).planeCommands(control, description),
                control = control,
            )
            SelectedItem(scene.items.find { it.id == selected }, Modifier.heightAtMost(CARD_SHARE))
        }
    }
}

@Composable
private fun SelectablePlane(
    scene: DiagramScene,
    state: PlaneState,
    control: PlaneControl,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    DiagramPlane(
        scene = scene,
        state = state,
        selected = selected,
        modifier =
            modifier.fillMaxWidth().planeGestures(control) { touch ->
                val item = scene.items.itemAt(touch, state.place)
                if (item != null && item.id != selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
                onSelect(item?.id)
            },
    )
}

// The [item] stays visible while its card closes.
@Composable
private fun SelectedItem(
    item: PlaneItem?,
    modifier: Modifier = Modifier,
) {
    var last by remember { mutableStateOf(item) }
    if (item != null) last = item
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = item != null,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
        modifier = modifier,
    ) {
        Box { last?.let { PlaneItemCard(it) } }
    }
}

// Whether a finger explores the screen. The list is then the first thing that the user gets.
@Composable
private fun rememberIsScreenRead(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}

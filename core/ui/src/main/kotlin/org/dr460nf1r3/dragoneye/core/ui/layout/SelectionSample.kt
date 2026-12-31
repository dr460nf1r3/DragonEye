package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.FabPosition
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.BarTextButton
import org.dr460nf1r3.dragoneye.core.ui.choice.SelectableRow
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

private const val ROWS = 3

/** A list with a selection, for the preview, the screenshots and the tests. */
@Composable
internal fun SelectionSample(
    isSelected: (Int) -> Boolean,
    onSelect: (Set<Int>) -> Unit = {},
    onOpen: (Int) -> Unit = {},
) {
    val all = List(ROWS) { it }.toSet()
    val selected = all.filterTo(mutableSetOf(), isSelected)
    Scaffold(
        topBar = {
            SelectionTopBar(
                count = selected.size,
                onClose = { onSelect(emptySet()) },
                onSelectAll = { onSelect(all) }.takeIf { selected != all },
            )
        },
        floatingActionButton = {
            FloatingBar(isAboveRows = true) {
                BarTextButton(
                    text = "Delete",
                    onClick = {},
                    icon = R.drawable.ui_delete,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { insets ->
        RefreshList(isRefreshing = false, onRefresh = {}, insets = insets, buttonHeight = FLOATING_BAR_HEIGHT) {
            items(ROWS) { index ->
                SelectableRow(
                    isSelected = if (selected.isEmpty()) null else index in selected,
                    onOpen = { onOpen(index) },
                    onToggle = { onSelect(if (index in selected) selected - index else selected + index) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = ROWS),
                    supportingContent = { Text("node") },
                    trailingContent = null,
                    modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
                ) { Text("web-$index") }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SelectionPreview() {
    DragonEyeTheme(isMotionRemoved = false) { SelectionSample(isSelected = { it == 1 }) }
}

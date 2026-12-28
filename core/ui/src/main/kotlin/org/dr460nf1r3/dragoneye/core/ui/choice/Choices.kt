package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Rows with one mark of which exactly one is chosen, apart from a value that is not in the list. */
@Composable
public fun <T> Choices(
    options: Options<T>,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        modifier = modifier.selectableGroup(),
    ) {
        options.choices.forEachIndexed { index, choice ->
            SegmentedListItem(
                selected = choice.value == options.chosen,
                onClick = { onChoose(choice.value) },
                modifier = choice.tag?.let(Modifier::testTag) ?: Modifier,
                shapes = ListItemDefaults.segmentedShapes(index = index, count = options.choices.size),
                colors = rowColors(),
                leadingContent = { RadioButton(selected = choice.value == options.chosen, onClick = null) },
                supportingContent = choice.explanation?.let { { Text(it) } },
            ) {
                Text(choice.name)
            }
        }
    }
}

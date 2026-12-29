package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItemDefaults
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
            RadioRow(
                name = choice.name,
                isChosen = choice.value == options.chosen,
                onChoose = { onChoose(choice.value) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = options.choices.size),
                modifier = choice.tag?.let(Modifier::testTag) ?: Modifier,
                hint = choice.explanation,
            )
        }
    }
}

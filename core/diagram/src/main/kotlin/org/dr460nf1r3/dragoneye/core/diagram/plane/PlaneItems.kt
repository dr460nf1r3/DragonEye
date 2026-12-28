package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.card.FactCard
import org.dr460nf1r3.dragoneye.core.diagram.card.FactLines
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val LEAST_HEIGHT = 48.dp

/** All that the drawing knows about one element. */
@Composable
internal fun PlaneItemCard(item: PlaneItem) {
    FactCard(title = item.title, note = item.note, facts = StableList(item.facts))
}

/** All elements as text, because a plane has no order that a screen reader could follow. */
@Composable
internal fun PlaneItemList(
    items: StableList<PlaneItem>,
    onOpen: (PlaneItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier) {
        items(items, key = PlaneItem::id) { item ->
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap, Alignment.CenterVertically),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item) }
                        .heightIn(min = LEAST_HEIGHT)
                        .padding(vertical = MaterialTheme.spacing.itemGap),
            ) {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                FactLines(note = item.note, facts = StableList(item.facts))
            }
            HorizontalDivider()
        }
    }
}

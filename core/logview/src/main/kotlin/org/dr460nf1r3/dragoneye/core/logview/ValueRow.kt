package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuButton
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * A label or a field with its actions. A copy has the whole [value], and the row has its start. A field of the text is
 * not a label, so [onFilter] is null for it.
 */
@Composable
internal fun ValueRow(
    name: String,
    value: String,
    index: Int,
    onCopy: (String) -> Unit,
    onFilter: ((isWanted: Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shownName = remember(name) { visibleName(name) }
    val copy =
        Menu.Entry(
            label = stringResource(R.string.logview_copy_value),
            onClick = { onCopy(value) },
            icon = R.drawable.logview_copy,
        )
    val filters =
        onFilter?.let { filter ->
            listOf(
                Menu.Entry(
                    label = stringResource(R.string.logview_filter_for),
                    onClick = { filter(true) },
                    icon = R.drawable.logview_filter_for,
                ),
                Menu.Entry(
                    label = stringResource(R.string.logview_filter_out),
                    onClick = { filter(false) },
                    icon = R.drawable.logview_filter_out,
                ),
            )
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().gapAbove(index, MaterialTheme.spacing.itemGap),
    ) {
        Fact(name = shownName, value = remember(value) { visibleName(value) }, modifier = Modifier.weight(1f))
        MenuButton(
            icon = Icons.drawable.ui_more,
            description = stringResource(R.string.logview_actions, shownName),
            menu = Menu(filters.orEmpty(), listOf(copy)),
            modifier = Modifier.iconAtEnd(),
        )
    }
}

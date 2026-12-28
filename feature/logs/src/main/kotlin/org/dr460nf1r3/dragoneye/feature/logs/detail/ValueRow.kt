package org.dr460nf1r3.dragoneye.feature.logs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuButton
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** A label or a field with its actions. A field of the text is not a label, so [onFilter] is null for it. */
@Composable
internal fun ValueRow(
    name: String,
    value: String,
    index: Int,
    onCopy: (String) -> Unit,
    onFilter: ((isWanted: Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val copy = Menu.Entry(stringResource(R.string.logs_copy_value)) { onCopy(value) }
    val filters =
        onFilter?.let { filter ->
            listOf(
                Menu.Entry(stringResource(R.string.logs_filter_for)) { filter(true) },
                Menu.Entry(stringResource(R.string.logs_filter_out)) { filter(false) },
            )
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().gapAbove(index, MaterialTheme.spacing.itemGap),
    ) {
        Fact(name = name, value = value, modifier = Modifier.weight(1f))
        MenuButton(
            icon = Icons.drawable.ui_more,
            description = stringResource(R.string.logs_actions, name),
            menu = Menu(filters.orEmpty() + copy),
            modifier = Modifier.iconAtEnd(),
        )
    }
}

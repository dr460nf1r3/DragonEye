package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The menu stays open after a tap, because the user can choose several pools. A cluster has too many for chips. */
@Composable
internal fun PoolMenu(
    overview: TargetOverview,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries =
        overview.poolNames.map { name ->
            Menu.Entry(name, onClick = { onToggle(name) }, isChosen = name in overview.filter.pools)
        }
    MenuAnchor(Menu(listOf(entries), isMulti = true), modifier) { _, onOpenChange ->
        FilterChip(
            selected = overview.filter.pools.isNotEmpty(),
            onClick = { onOpenChange(true) },
            shape = CircleShape,
            label = { Text(overview.poolLabel()) },
            trailingIcon = {
                Icon(
                    painter = painterResource(Icons.drawable.ui_drop_down),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
    }
}

@Composable
@ReadOnlyComposable
private fun TargetOverview.poolLabel(): String =
    when (filter.pools.size) {
        0 -> stringResource(R.string.targets_pools_all)
        1 -> filter.pools.first()
        else -> stringResource(R.string.targets_pools_chosen, filter.pools.size)
    }

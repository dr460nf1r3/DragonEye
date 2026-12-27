package org.dr460nf1r3.dragoneye.feature.dashboards.variable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChipLabel
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChipRow
import org.dr460nf1r3.dragoneye.feature.dashboards.component.MAX_CHIP_WIDTH
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState

@Composable
internal fun VariableChips(
    state: DashboardState.Content,
    onOpen: (name: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ChipRow(contentPadding, modifier) {
        items(state.variables, key = { it.variable.name }) { variable ->
            AssistChip(
                onClick = { onOpen(variable.variable.name) },
                enabled = variable.variable !is Variable.Unsupported,
                label = { ChipLabel(variable.text()) },
                trailingIcon = { Icon(painterResource(R.drawable.dashboards_expand), contentDescription = null) },
                shape = CircleShape,
                colors =
                    AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        trailingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                border = null,
                modifier = Modifier.widthIn(max = MAX_CHIP_WIDTH),
            )
        }
    }
}

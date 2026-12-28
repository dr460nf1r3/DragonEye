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
import org.dr460nf1r3.dragoneye.core.ui.layout.MaxChipWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChipLabel
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun VariableChips(
    state: DashboardState.Content,
    onOpen: (name: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ScrollingChipRow(modifier, contentPadding) {
        items(state.variables, key = { it.variable.name }) { variable ->
            AssistChip(
                onClick = { onOpen(variable.variable.name) },
                enabled = variable.variable !is Variable.Unsupported && state.snapshot == null,
                label = { ChipLabel(variable.text()) },
                trailingIcon = { Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null) },
                shape = CircleShape,
                colors =
                    AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        trailingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                border = null,
                modifier = Modifier.widthIn(max = MaxChipWidth),
            )
        }
    }
}

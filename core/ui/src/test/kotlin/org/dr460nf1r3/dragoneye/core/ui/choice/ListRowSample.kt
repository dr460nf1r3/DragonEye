package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

internal const val LEADING = "leading"
internal const val TRAILING = "trailing"
internal const val FOUR_LINES = "instance: web-1:9100\njob: node\n16 minutes ago"

/** Rows with one, two and four lines of text. */
@Composable
internal fun RowSample() {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        modifier = Modifier.padding(16.dp),
    ) {
        AlertSample(hint = null)
        CheckRow(name = "Mail", isChosen = false, onToggle = {}, shapes = singleRowShapes())
        AlertSample(hint = "Active")
        RadioRow(
            name = "OIDC provider",
            isChosen = false,
            onChoose = {},
            shapes = singleRowShapes(),
            hint = "Recommended",
        )
        AlertSample(hint = FOUR_LINES)
        CheckRow(name = "Mail", isChosen = true, onToggle = {}, shapes = singleRowShapes(), hint = FOUR_LINES)
        RadioRow(name = "OIDC provider", isChosen = true, onChoose = {}, shapes = singleRowShapes(), hint = FOUR_LINES)
        SwitchRow(name = "Data for offline use", hint = FOUR_LINES, isOn = true, onChange = {})
    }
}

@Composable
private fun AlertSample(hint: String?) {
    ListRow(
        onClick = {},
        leadingContent = { StatusMark(Severity.WARNING, contentDescription = null) },
        trailingContent = { Icon(painterResource(R.drawable.ui_drop_down), contentDescription = null) },
        supportingContent = hint?.let { { Text(it) } },
    ) { Text("Swap is filling up") }
}

/** The kinds of rows with the test tags [LEADING] and [TRAILING] at their elements. */
internal val TAGGED_ROWS: Map<String, @Composable () -> Unit> =
    mapOf(
        "action" to {
            ListRow(
                onClick = {},
                leadingContent = { Icon(painterResource(R.drawable.ui_done), null, Modifier.testTag(LEADING)) },
                trailingContent = { Icon(painterResource(R.drawable.ui_done), null, Modifier.testTag(TRAILING)) },
                supportingContent = { Text(FOUR_LINES) },
            ) { Text("Alert") }
        },
        "choice" to {
            ListRow(
                isChosen = true,
                onChoose = {},
                leadingContent = { RadioButton(selected = true, onClick = null, Modifier.testTag(LEADING)) },
                supportingContent = { Text(FOUR_LINES) },
            ) { Text("OIDC provider") }
        },
        "toggle" to {
            ToggleRow(
                name = "Data for offline use",
                hint = FOUR_LINES,
                isOn = true,
                onChange = {},
                shapes = singleRowShapes(),
                trailingContent = { Switch(checked = true, onCheckedChange = null, Modifier.testTag(TRAILING)) },
            )
        },
    )

package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.ruleOf
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.look
import org.dr460nf1r3.dragoneye.core.ui.status.title
import org.dr460nf1r3.dragoneye.feature.notifications.R

@Composable
internal fun SeveritySection(
    rules: NotificationRules,
    onChange: ((NotificationRules) -> NotificationRules) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf<AlertSeverity?>(null) }
    Section(stringResource(R.string.notifications_severities), modifier, itemGap = ListItemDefaults.SegmentedGap) {
        AlertSeverity.entries.forEachIndexed { index, severity ->
            val rule = rules.ruleOf(severity)
            SegmentedListItem(
                onClick = { open = severity },
                shapes = ListItemDefaults.segmentedShapes(index, AlertSeverity.entries.size),
                colors = rowColors(),
                leadingContent = { StatusMark(severity.look, contentDescription = null) },
                supportingContent = {
                    Text(
                        stringResource(
                            R.string.notifications_rule,
                            stringResource(rule.usual.label),
                            stringResource(rule.quiet.label),
                        ),
                    )
                },
            ) { Text(stringResource(severity.title)) }
        }
    }
    open?.let { severity ->
        RuleSheet(
            severity = severity,
            rule = rules.ruleOf(severity),
            onChange = { change ->
                onChange { it.copy(severities = it.severities + (severity to change(it.ruleOf(severity)))) }
            },
            onClose = { open = null },
        )
    }
}

package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.notify.ruleOf
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.Option
import org.dr460nf1r3.dragoneye.feature.notifications.component.Options
import org.dr460nf1r3.dragoneye.feature.notifications.component.RadioRows
import org.dr460nf1r3.dragoneye.feature.notifications.component.Section
import org.dr460nf1r3.dragoneye.feature.notifications.component.rowColors
import org.dr460nf1r3.dragoneye.feature.notifications.component.rowShapes

@Composable
internal fun SeveritySection(
    rules: NotificationRules,
    onChange: ((NotificationRules) -> NotificationRules) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf<AlertSeverity?>(null) }
    Section(stringResource(R.string.notifications_severities), modifier) {
        AlertSeverity.entries.forEachIndexed { index, severity ->
            val rule = rules.ruleOf(severity)
            SegmentedListItem(
                onClick = { open = severity },
                shapes = rowShapes(index, AlertSeverity.entries.size),
                colors = rowColors(),
                leadingContent = { StatusMark(severity.look.mark, contentDescription = null) },
                supportingContent = {
                    Text(
                        stringResource(
                            R.string.notifications_rule,
                            stringResource(rule.usual.label),
                            stringResource(rule.quiet.label),
                        ),
                    )
                },
            ) { Text(stringResource(severity.look.label)) }
        }
    }
    open?.let { severity ->
        RuleDialog(
            severity = severity,
            rule = rules.ruleOf(severity),
            onChange = { change ->
                onChange { it.copy(severities = it.severities + (severity to change(it.ruleOf(severity)))) }
            },
            onClose = { open = null },
        )
    }
}

/** Each tap is saved at once, as everywhere on the screen, so the dialog only has one button. */
@Composable
internal fun RuleDialog(
    severity: AlertSeverity,
    rule: SeverityRule,
    onChange: ((SeverityRule) -> SeverityRule) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(severity.look.label)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Section(stringResource(R.string.notifications_usual)) {
                    DeliveryRows(rule.usual, onChoose = { chosen -> onChange { it.copy(usual = chosen) } })
                }
                Section(stringResource(R.string.notifications_quiet)) {
                    DeliveryRows(rule.quiet, onChoose = { chosen -> onChange { it.copy(quiet = chosen) } })
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.notifications_done)) } },
        modifier = modifier,
    )
}

@Composable
private fun DeliveryRows(
    chosen: Delivery,
    onChoose: (Delivery) -> Unit,
) {
    RadioRows(
        options = Options(Delivery.entries.reversed().map { Option(it, stringResource(it.label)) }, chosen),
        onChoose = onChoose,
    )
}

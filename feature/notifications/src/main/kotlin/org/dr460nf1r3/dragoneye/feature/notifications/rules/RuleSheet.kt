package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.ui.choice.Choice
import org.dr460nf1r3.dragoneye.core.ui.choice.Choices
import org.dr460nf1r3.dragoneye.core.ui.choice.Options
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.status.title
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** Each tap is saved at once, as everywhere on the screen, so there is no button to apply it. */
@Composable
internal fun RuleSheet(
    severity: AlertSeverity,
    rule: SeverityRule,
    onChange: ((SeverityRule) -> SeverityRule) -> Unit,
    onClose: () -> Unit,
) {
    ChoiceSheet(onClose) {
        SheetColumn(gap = MaterialTheme.spacing.sectionGap) {
            Text(
                text = stringResource(severity.title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.semantics { heading() },
            )
            DeliverySection(
                title = stringResource(R.string.notifications_usual),
                chosen = rule.usual,
                onChoose = { chosen -> onChange { it.copy(usual = chosen) } },
            )
            DeliverySection(
                title = stringResource(R.string.notifications_quiet),
                chosen = rule.quiet,
                onChoose = { chosen -> onChange { it.copy(quiet = chosen) } },
            )
        }
    }
}

@Composable
private fun DeliverySection(
    title: String,
    chosen: Delivery,
    onChoose: (Delivery) -> Unit,
) {
    Section(title) {
        Choices(
            options = Options(Delivery.entries.reversed().map { Choice(it, stringResource(it.label)) }, chosen),
            onChoose = onChoose,
        )
    }
}

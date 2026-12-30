package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val MATCHER = LabelMatcher(name = "instance", value = "node.*", operation = LabelMatcher.Operation.MATCHES)
private const val LONG = "/system.slice/system-systemd\\x2dcryptsetup.slice/systemd-cryptsetup@root.service"

/** One chip of each kind, and its long form. */
@Composable
internal fun ChipSample() {
    val spacing = MaterialTheme.spacing
    Column(Modifier.padding(spacing.screenMargin), Arrangement.spacedBy(spacing.sectionGap)) {
        Section("Choices") {
            ChipRow {
                ChoiceChip("Chosen", isChosen = true, onClick = {})
                ChoiceChip("Not chosen", isChosen = false, onClick = {})
                ChoiceChip(text = "Down 1", isChosen = false, onClick = {}, mark = Severity.CRITICAL)
                MenuChip("All pools", Menu())
            }
        }
        Section("Actions") {
            ChipRow {
                ActionChip("Add label", onClick = {}, icon = R.drawable.ui_add)
                ActionChip("maintenance", onClick = {})
            }
        }
        Section("A tap removes or changes it") {
            ChipRow {
                RemovableChip(MATCHER.toPillText(), description = "Remove", onRemove = {})
                RemovableChip(PillText(LONG.repeat(3)), description = "Remove", onRemove = {})
                Pill(PillText(value = "critical", name = "severity: "), onClick = {})
            }
        }
    }
}

/** The pills that only inform, on each area that they can be on. */
@Composable
internal fun PillAreasSample() {
    val colors = MaterialTheme.colorScheme
    val areas =
        mapOf(
            "Screen" to colors.surface,
            "Sheet, pane or expired silence" to colors.surfaceContainerLow,
            "Card or row" to colors.surfaceContainer,
        )
    Column {
        areas.forEach { (name, color) ->
            Surface(color = color, modifier = Modifier.fillMaxWidth()) {
                val spacing = MaterialTheme.spacing
                Column(Modifier.padding(spacing.cardPadding), Arrangement.spacedBy(spacing.itemGap)) {
                    Text(name)
                    ChipRow {
                        Pill(PillText(value = "DiskFull", name = "alertname: "))
                        Pill(MATCHER.toPillText())
                        Pill(PillText("deploy"))
                    }
                }
            }
        }
    }
}

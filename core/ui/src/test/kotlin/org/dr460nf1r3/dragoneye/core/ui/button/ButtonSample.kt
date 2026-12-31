package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** All shared buttons in their groups. */
@Composable
internal fun ButtonSample(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        modifier = modifier.fillMaxWidth().padding(MaterialTheme.spacing.screenMargin),
    ) {
        MainButton("Silence until 1:00 PM", onClick = {})
        MainButton("Save", onClick = {}, isEnabled = false)
        MainButton("Empty silence", onClick = {}, icon = R.drawable.ui_add)
        ChipRow {
            FirstButton("Run", onClick = {}, icon = R.drawable.ui_query)
            SecondButton("Show alerts", onClick = {})
            OtherButton("Runbook", onClick = {}, icon = R.drawable.ui_browser)
            OtherButton(text = "Links", onClick = {}, icon = R.drawable.ui_dashboard, hasMenu = true)
        }
        ChipRow {
            SecondButton("= equals", onClick = {}, hasMenu = true)
            SummaryButton(text = "web-1", rest = " +2", onClick = {}) { StatusMark(Severity.WARNING, null, size = it) }
            SplitSample(isOnSeverity = false)
        }
        listOf(Severity.CRITICAL, Severity.WARNING).forEach { severity ->
            NoticeCard(severity, title = "HostDown", explanation = "web-1 does not answer.") {
                ChipRow {
                    FirstButton("Acknowledge", onClick = {})
                    SplitSample(isOnSeverity = true)
                    NoticeButton("Not now", onClick = {})
                }
            }
        }
        EdgeTextButton("Add matcher", onClick = {}, icon = R.drawable.ui_add)
        HorizontalFloatingToolbar(expanded = true) {
            BarTextButton(
                text = "Last 6 hours",
                onClick = {},
                modifier = Modifier.align(Alignment.CenterVertically),
                icon = R.drawable.ui_history,
            )
            BarSplitButton(
                icon = R.drawable.ui_history,
                description = "Refresh",
                onClick = {},
                choice = BarChoice(name = "Interval", value = "30s", menu = Menu()),
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
private fun SplitSample(isOnSeverity: Boolean) =
    SplitButton(
        text = "Silence",
        onClick = {},
        menu = Menu(),
        menuDescription = "Periods",
        isOnSeverity = isOnSeverity,
    )

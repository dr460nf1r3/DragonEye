package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.ui.state.Emptiness
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.text
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.theme.isFontLarge
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * How many alerts of each severity are active. A tap shows only this severity. While the phone does not know the alerts
 * of a profile, nobody can say that no alert fires.
 */
@Composable
internal fun SeveritySummary(
    state: AlertListState.Content,
    onToggle: (AlertSeverity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val counts = state.summary
    val chosen = state.choice.filter.severities
    val shown = AlertSeverity.entries.filter { it in counts || it in chosen }
    val time = state.time
    if (shown.isEmpty()) {
        if (time == null || !state.isComplete) return
        val hasAlerts = state.loaded.any { it.alerts.isNotEmpty() }
        val text = (if (hasAlerts) Emptiness.ACTIVE_ALERTS else Emptiness.ALERTS).text(time)
        NoticeCard(
            severity = text.severity,
            title = text.title,
            explanation = text.explanation,
            modifier = modifier,
        )
    } else {
        val gap = Arrangement.spacedBy(MaterialTheme.spacing.cardGap)
        val tile: @Composable (AlertSeverity, Modifier) -> Unit = { severity, inTile ->
            Tile(
                severity = severity,
                count = counts[severity] ?: 0,
                isChosen = severity in chosen,
                onToggle = { onToggle(severity) },
                modifier = inTile,
            )
        }
        if (isFontLarge) {
            Column(verticalArrangement = gap, modifier = modifier) {
                shown.forEach { tile(it, Modifier.fillMaxWidth()) }
            }
        } else {
            Row(horizontalArrangement = gap, modifier = modifier) { shown.forEach { tile(it, Modifier.weight(1f)) } }
        }
    }
}

@Composable
private fun Tile(
    severity: AlertSeverity,
    count: Int,
    isChosen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = MaterialTheme.colorScheme.containerOf(severity.look)
    val corner by animateDpAsState(
        targetValue = if (isChosen) 12.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "corner of a severity",
    )
    Surface(
        checked = isChosen,
        onCheckedChange = { onToggle() },
        color = container.color,
        contentColor = container.onColor,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        border = if (isChosen) BorderStroke(3.dp, container.onColor) else null,
        modifier = modifier,
    ) {
        Column(Modifier.padding(MaterialTheme.spacing.cardPadding)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusMark(severity.look, contentDescription = null, size = 28.dp)
                Text("$count", style = MaterialTheme.typography.headlineMediumEmphasized)
                if (isFontLarge) Name(severity)
            }
            if (!isFontLarge) Name(severity)
        }
    }
}

@Composable
private fun Name(severity: AlertSeverity) {
    Text(stringResource(severity.title), style = MaterialTheme.typography.labelLarge, maxLines = 1)
}

package org.dr460nf1r3.dragoneye.core.diagram.card

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.FactRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * All that a drawing knows about one element, and the [content] below it. A screen reader reads it when the user
 * selects another one.
 */
@Composable
internal fun FactCard(
    title: String,
    facts: StableList<PlaneFact>,
    modifier: Modifier = Modifier,
    note: String = "",
    content: @Composable () -> Unit = {},
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        CardColumn(gap = MaterialTheme.spacing.itemGap, modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.semantics { heading() },
            )
            FactLines(note = note, facts = facts)
            content()
        }
    }
}

/** The [note] is a second title. It can be empty. */
@Composable
internal fun FactLines(
    note: String,
    facts: StableList<PlaneFact>,
) {
    if (note.isNotEmpty()) {
        Text(
            text = note,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    facts.forEach { fact ->
        FactRow(fact.name) {
            Text(fact.value, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
        }
    }
}

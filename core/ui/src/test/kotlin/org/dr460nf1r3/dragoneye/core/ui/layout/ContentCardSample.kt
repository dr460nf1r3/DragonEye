package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The cards next to a row, on the colour of a screen and on the one of a sheet. */
@Composable
internal fun ContentCardSample() {
    Column {
        Cards("On a screen", MaterialTheme.colorScheme.surface) {
            ContentCard(onOpen = {}, isActive = false) { Text("Ended Mar 14, 3:00 PM") }
        }
        Cards("On a sheet", MaterialTheme.colorScheme.surfaceContainerLow)
    }
}

@Composable
private fun Cards(
    place: String,
    background: Color,
    content: @Composable () -> Unit = {},
) {
    val spacing = MaterialTheme.spacing
    Surface(color = background, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(spacing.screenMargin), Arrangement.spacedBy(spacing.cardGap)) {
            Text(place, style = MaterialTheme.typography.titleMedium)
            ListRow(onClick = {}) { Text("A row") }
            ContentCard(gap = spacing.itemGap) {
                Text("Prometheus", style = MaterialTheme.typography.titleMediumEmphasized)
                Text("Version 3.16.0")
            }
            ContentCard(onOpen = {}) {
                Text("Replacement of the disks", style = MaterialTheme.typography.titleMediumEmphasized)
                Text("Until Mar 15, 3:00 PM. A tap opens this silence, whose text has more than one line.")
            }
            content()
        }
    }
}

package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** What a sheet shows whose content scrolls by itself. */
@Composable
public fun ChoicePage(
    title: String,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val margin = MaterialTheme.spacing.sheetMargin
    VisibleSizes {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
            modifier = modifier.fillMaxWidth().padding(start = margin, end = margin, bottom = margin),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    modifier = Modifier.semantics { heading() },
                )
                if (!explanation.isNullOrBlank()) {
                    Text(
                        text = explanation,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            content()
        }
    }
}

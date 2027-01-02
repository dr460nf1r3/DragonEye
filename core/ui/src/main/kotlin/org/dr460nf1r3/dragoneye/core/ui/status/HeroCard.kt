package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val MARK = 56.dp

/**
 * The large area at the top of a screen with its most important state. The [mark] is next to the [title] and gets its
 * size. The [hint] is the time of the state.
 */
@Composable
public fun HeroCard(
    container: SeverityContainer,
    title: String,
    hint: String?,
    mark: @Composable (size: Dp) -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleMediumEmphasized,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = container.color,
        contentColor = container.onColor,
        shape = MaterialTheme.shapes.extraLargeIncreased,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                mark(MARK)
                Column(Modifier.weight(1f)) {
                    Text(title, style = titleStyle)
                    hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            content()
        }
    }
}

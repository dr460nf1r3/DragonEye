package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The name of the content below it, without space around it. */
@Composable
public fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = modifier.semantics { heading() },
    )
}

/** The space around a heading that is an item of a list. The first element of a screen has no space above it. */
@Composable
@ReadOnlyComposable
public fun Modifier.headingItem(isFirst: Boolean): Modifier {
    val spacing = MaterialTheme.spacing
    return padding(top = if (isFirst) 0.dp else spacing.sectionGap, bottom = spacing.headingGap)
}

/** A heading with its content. */
@Composable
public fun Section(
    title: String,
    modifier: Modifier = Modifier,
    itemGap: Dp = MaterialTheme.spacing.itemGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.headingGap), modifier = modifier) {
        SectionHeading(title)
        VisibleSizes {
            Column(
                verticalArrangement = Arrangement.spacedBy(itemGap),
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

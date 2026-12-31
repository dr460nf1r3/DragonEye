package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A row with the [value] below its [name], which opens the choice of another one. The [content] is at its end. */
@Composable
public fun SelectRow(
    name: String,
    value: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    explanation: String? = null,
    content: @Composable RowScope.() -> Unit = { if (isEnabled) OpenArrow() },
) {
    ListRow(
        onClick = onOpen,
        modifier = modifier,
        isEnabled = isEnabled,
        colors = readableColors(),
        overlineContent = { Text(name) },
        supportingContent = explanation?.let { { Text(it) } },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        },
    ) { Text(value) }
}

/** The last element of a [SelectRow] that opens its choice. */
@Composable
public fun OpenArrow(modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ui_expand), contentDescription = null, modifier = modifier)
}

// A disabled row stays readable, because the user opens the list of a snapshot to read it.
@Composable
private fun readableColors(): ListItemColors =
    rowColors().run {
        copy(
            disabledContentColor = contentColor,
            disabledOverlineContentColor = overlineContentColor,
            disabledSupportingContentColor = supportingContentColor,
            disabledTrailingContentColor = trailingContentColor,
        )
    }

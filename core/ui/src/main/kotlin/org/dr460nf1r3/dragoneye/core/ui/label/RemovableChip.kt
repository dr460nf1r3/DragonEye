package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The user can write a filter that would fill the screen.
private const val MAX_LINES = 3

/** A part of a filter or a tag that a tap removes. The [description] is for TalkBack and says so. */
@Composable
public fun RemovableChip(
    text: PillText,
    description: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActivePill(onRemove, modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.chipPadding),
        ) {
            PillLine(text, Modifier.weight(1f, fill = false), maxLines = MAX_LINES)
            Icon(
                painter = painterResource(R.drawable.ui_clear),
                contentDescription = description,
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        }
    }
}

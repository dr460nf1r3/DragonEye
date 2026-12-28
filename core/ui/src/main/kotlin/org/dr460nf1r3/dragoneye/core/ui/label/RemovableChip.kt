package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.ui.R

/** A part of a filter that a tap removes. The [description] is for TalkBack and says so. */
@Composable
public fun RemovableChip(
    text: String,
    description: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = {
            Icon(
                painter = painterResource(R.drawable.ui_clear),
                contentDescription = description,
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
        shape = CircleShape,
        modifier = modifier,
    )
}

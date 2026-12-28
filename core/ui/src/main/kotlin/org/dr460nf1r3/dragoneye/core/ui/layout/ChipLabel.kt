package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

@Composable
public fun ChipLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

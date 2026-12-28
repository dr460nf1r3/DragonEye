package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor

/**
 * The second button on an area with a meaning, for example in a [NoticeCard]. It has the colour of the text around it,
 * because the one of an [OutlinedButton] only fits a surface.
 */
@Composable
public fun NoticeButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val color = LocalContentColor.current
    OutlinedButton(
        onClick = onClick,
        enabled = isEnabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = ButtonDefaults.outlinedButtonBorder(isEnabled).copy(brush = SolidColor(color)),
        modifier = modifier,
    ) {
        Text(label)
    }
}

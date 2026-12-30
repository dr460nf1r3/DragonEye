package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight

/**
 * Shows the most important one of several values and opens the list of all of them. A long [text] is cut off, and the
 * [rest] with the number of the others stays. The [mark] tells the state of the values, in the
 * size of an icon.
 */
@Composable
public fun SummaryButton(
    text: String,
    rest: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: @Composable (size: Dp) -> Unit,
) {
    RankButton(
        look = ButtonLook(ButtonDefaults.filledTonalButtonColors()),
        text = text,
        onClick = onClick,
        isEnabled = true,
        modifier = modifier.heightIn(min = ConnectedButtonHeight),
        mark = ButtonMark { mark(ButtonDefaults.SmallIconSize) },
        rest = rest,
        hasMenu = true,
        isOneLine = true,
    )
}

package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The height of an [AddButton], for the end of the list below it. */
public val AddButtonHeight: Dp = 56.dp

// A scaffold already leaves this space at the end and below the button.
private val SCAFFOLD_MARGIN = 16.dp

/**
 * The floating button of a scaffold that adds an element. TalkBack reads the icon, because Material hides the text of
 * this button from it.
 */
@Composable
public fun AddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = MaterialTheme.spacing.screenMargin - SCAFFOLD_MARGIN
    ExtendedFloatingActionButton(
        text = { Text(text) },
        icon = { Icon(painterResource(R.drawable.ui_add), contentDescription = text) },
        onClick = onClick,
        modifier = modifier.padding(end = margin, bottom = margin),
    )
}

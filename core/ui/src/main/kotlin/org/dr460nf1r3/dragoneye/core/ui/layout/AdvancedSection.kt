package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * What only a few users of a form need. It is closed at first, and opens below its button. A problem inside keeps it
 * open, because the user must see it.
 */
@Composable
public fun AdvancedSection(
    modifier: Modifier = Modifier,
    hasProblem: Boolean = false,
    gap: Dp = MaterialTheme.spacing.sectionGap,
    content: @Composable () -> Unit,
) {
    var isOpened by rememberSaveable { mutableStateOf(false) }
    val isOpen = isOpened || hasProblem
    val state = stringResource(if (isOpen) R.string.ui_opened else R.string.ui_closed)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        EdgeTextButton(
            text = stringResource(R.string.ui_advanced),
            onClick = { isOpened = !isOpen },
            modifier = Modifier.semantics { stateDescription = state },
            icon = if (isOpen) R.drawable.ui_collapse else R.drawable.ui_expand,
        )
        AnimatedVisibility(visible = isOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) { content() }
        }
    }
}

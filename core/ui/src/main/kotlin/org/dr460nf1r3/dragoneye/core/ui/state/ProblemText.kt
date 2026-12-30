package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** What is wrong with an input, if it is not the text of one field. */
@Composable
public fun ProblemText(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    ProblemText(stringResource(text), modifier)
}

/** The same for a text that has a part from Android or a server. */
@Composable
public fun ProblemText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}

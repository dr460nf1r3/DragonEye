package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusText

/** What is wrong with an input, if it is not the text of one field. An error of a service is an [ErrorCard]. */
@Composable
public fun ProblemText(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    ProblemText(stringResource(text), modifier)
}

/** A [ProblemText] for a text with a part that changes. A screen reader speaks it when it appears. */
@Composable
public fun ProblemText(
    text: String,
    modifier: Modifier = Modifier,
) {
    ProblemLine(text, modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite })
}

/** A [ProblemText] below a field, which already tells it to a screen reader. */
@Composable
internal fun SilentProblemText(
    text: String,
    modifier: Modifier = Modifier,
) {
    ProblemLine(text, modifier, textModifier = Modifier.semantics { hideFromAccessibility() })
}

@Composable
private fun ProblemLine(
    text: String,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
) {
    StatusText(
        severity = Severity.CRITICAL,
        text = text,
        style = MaterialTheme.typography.bodySmall,
        markSize = 16.dp,
        modifier = modifier,
        textModifier = textModifier,
        color = MaterialTheme.colorScheme.error,
    )
}

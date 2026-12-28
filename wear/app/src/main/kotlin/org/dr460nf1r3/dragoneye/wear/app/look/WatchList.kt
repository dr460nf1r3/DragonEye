package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.lazy.rememberTransformationSpec

/** Each screen is a list, because with a large font no text fits on a round display. The crown scrolls it. */
@Composable
internal fun WatchList(
    edge: EdgeAction?,
    content: WatchListScope.() -> Unit,
) {
    val list = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    if (edge == null) {
        ScreenScaffold(scrollState = list) { padding ->
            TransformingLazyColumn(Modifier.fillMaxSize(), list, padding) { WatchListScope(this, spec).content() }
        }
    } else {
        ScreenScaffold(scrollState = list, edgeButton = { Edge(edge) }) { padding ->
            TransformingLazyColumn(Modifier.fillMaxSize(), list, padding) { WatchListScope(this, spec).content() }
        }
    }
}

@Composable
private fun Edge(action: EdgeAction) {
    EdgeButton(
        onClick = action.onClick,
        modifier = Modifier.semantics { contentDescription = action.description },
        buttonSize = EdgeButtonSize.Medium,
        enabled = action.isEnabled,
    ) { ShrunkLine(action.label) }
}

// The button is too narrow for a long word with a large font.
@Composable
private fun ShrunkLine(text: String) {
    val style = LocalTextStyle.current
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.bodyExtraSmall.fontSize,
                maxFontSize = style.fontSize,
            ),
    )
}

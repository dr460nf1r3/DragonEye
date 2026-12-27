package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** A name above its value. TalkBack reads them together. */
@Composable
internal fun Fact(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    nameColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(name, color = nameColor, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun Heading(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(text),
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = modifier.semantics { heading() },
    )
}

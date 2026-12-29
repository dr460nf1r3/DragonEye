package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val WAITING_HEIGHT = 48.dp

/**
 * A part of a sheet or a card whose [content] comes later. It has the height of the content and not of the screen, and
 * the content is never lower than the mark that was in its place. A sheet thus does not shrink after it opened.
 */
@Composable
public fun AwaitedContent(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isLoading) {
        LoadingPart(modifier)
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
            modifier = modifier.fillMaxWidth().heightIn(min = WAITING_HEIGHT),
            content = content,
        )
    }
}

/** What [AwaitedContent] shows while it waits. */
@Composable
public fun LoadingPart(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.ui_loading)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().height(WAITING_HEIGHT)) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}

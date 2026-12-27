package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.history.R

private val DETAIL_WIDTH = 400.dp

@Composable
internal fun DetailPane(
    isEmpty: Boolean,
    bottom: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.padding(end = 16.dp, bottom = bottom + 16.dp).width(DETAIL_WIDTH).fillMaxHeight(),
    ) {
        if (isEmpty) {
            EmptyState(
                title = stringResource(R.string.history_choose),
                explanation = stringResource(R.string.history_choose_hint),
            )
        } else {
            content()
        }
    }
}

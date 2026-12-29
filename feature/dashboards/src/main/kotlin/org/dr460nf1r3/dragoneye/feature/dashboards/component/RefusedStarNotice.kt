package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.RefusedWriteNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar

@Composable
internal fun RefusedStarNotice(
    refused: RefusedStar,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RefusedWriteNotice(
        title = stringResource(R.string.dashboards_star_refused),
        error = refused.error,
        onRetry = onRetry,
        onSignIn = onSignIn,
        modifier = modifier,
    )
}

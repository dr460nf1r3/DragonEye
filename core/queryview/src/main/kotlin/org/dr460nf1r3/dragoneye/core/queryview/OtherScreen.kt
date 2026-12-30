package org.dr460nf1r3.dragoneye.core.queryview

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ContentCard
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** In place of the lines, because the log screen cannot show the numbers of a query. */
@Composable
public fun NumbersCard(
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OtherScreenCard(
        title = R.string.queryview_numbers,
        explanation = R.string.queryview_numbers_hint,
        button = R.string.queryview_numbers_open,
        onOpen = onOpenConsole,
        modifier = modifier,
    )
}

/** In place of the graph or the table, because the query console cannot show the lines of a query. */
@Composable
public fun LinesCard(
    onOpenLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OtherScreenCard(
        title = R.string.queryview_lines,
        explanation = R.string.queryview_lines_hint,
        button = R.string.queryview_lines_open,
        onOpen = onOpenLogs,
        modifier = modifier,
    )
}

/** The profile has no Loki data source, and the page of the profile has the choice. */
@Composable
public fun NoLogSource(
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.queryview_no_source),
        explanation = stringResource(R.string.queryview_no_source_hint),
        modifier = modifier,
    ) {
        FirstButton(stringResource(R.string.queryview_open_profile), onOpenProfile)
    }
}

@Composable
private fun OtherScreenCard(
    @StringRes title: Int,
    @StringRes explanation: Int,
    @StringRes button: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                text = stringResource(explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MainButton(stringResource(button), onOpen)
    }
}

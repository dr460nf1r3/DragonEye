package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.ProblemCard
import java.time.ZoneId

// The last buttons stay above the button for a new silence.
private val SPACE_FOR_BUTTON = 96.dp

@Composable
internal fun SilenceSections(
    state: SilenceListState.Content,
    zone: ZoneId,
    actions: SilenceListActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val direction = LocalLayoutDirection.current
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = modifier.fillMaxSize().padding(top = insets.calculateTopPadding()),
    ) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = insets.calculateStartPadding(direction) + 16.dp,
                    end = insets.calculateEndPadding(direction) + 16.dp,
                    bottom = insets.calculateBottomPadding() + SPACE_FOR_BUTTON,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            state.problem?.let {
                item(key = "problem") { ProblemCard(it, actions.onSignIn, onRetry = actions.onRefresh) }
            }
            if (state.sections.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.silences_empty),
                        explanation = stringResource(R.string.silences_empty_hint),
                        modifier = Modifier.fillParentMaxHeight(EMPTY_SHARE),
                    )
                }
            }
            state.sections.forEach { section ->
                item(key = section.state) { SectionTitle(section.state) }
                items(section.silences, key = { it.id.value }) { silence ->
                    SilenceCard(
                        silence = silence,
                        zone = zone,
                        onOpen = { actions.onOpen(silence) },
                        onExtend = { actions.onExtend(silence, it) },
                        onExpire = { actions.onExpire(silence) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

private const val EMPTY_SHARE = 0.8f

@Composable
private fun SectionTitle(
    state: SilenceState,
    modifier: Modifier = Modifier,
) {
    val title =
        when (state) {
            SilenceState.ACTIVE -> R.string.silences_active
            SilenceState.PENDING -> R.string.silences_pending
            SilenceState.EXPIRED -> R.string.silences_expired
        }
    Text(
        text = stringResource(title),
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = modifier.semantics { heading() }.padding(top = 16.dp),
    )
}

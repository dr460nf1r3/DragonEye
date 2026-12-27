package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.feature.health.report.FactWriter
import org.dr460nf1r3.dragoneye.feature.health.report.HealthText
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceContent
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceFacts
import org.dr460nf1r3.dragoneye.feature.health.report.report
import java.time.ZoneId

private val CARD_WIDTH = 340.dp
private val GAP = 12.dp

/** One card for each service, in as many columns as the window has room for. */
@Composable
internal fun ServiceGrid(
    state: StackHealthState.Loaded,
    zone: ZoneId,
    actions: StackHealthActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val report = remember(state.health) { state.health.report() }
    val text = remember(context, locale, state.readAt) { HealthText(context, locale, state.readAt) }
    val services =
        remember(report, text) {
            val facts = ServiceFacts(state.health, FactWriter(report.problems, text))
            report.services.map { ServiceContent(it, facts.factsOf(it.service)) }
        }
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = state.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = insets.calculateTopPadding()),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(CARD_WIDTH),
            contentPadding = insets + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(GAP),
            verticalItemSpacing = GAP,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "summary", span = StaggeredGridItemSpan.FullLine) {
                HealthSummary(
                    report = report,
                    readAt = text.clock(zone),
                    isRefreshing = state.isRefreshing,
                    actions = actions,
                )
            }
            items(items = services, key = { it.report.service }) { content ->
                ServiceCard(content = content, actions = actions, modifier = Modifier.animateItem())
            }
        }
    }
}

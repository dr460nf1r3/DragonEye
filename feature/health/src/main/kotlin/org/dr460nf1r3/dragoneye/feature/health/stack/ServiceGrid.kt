package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshBox
import org.dr460nf1r3.dragoneye.core.ui.layout.belowBar
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.health.report.FactWriter
import org.dr460nf1r3.dragoneye.feature.health.report.HealthText
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceContent
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceFacts
import org.dr460nf1r3.dragoneye.feature.health.report.report
import java.time.ZoneId

private val CARD_WIDTH = 340.dp

/** One card for each service, in as many columns as the window has room for. */
@Composable
internal fun ServiceGrid(
    loaded: FeedState.Loaded<ProfileHealth>,
    zone: ZoneId,
    actions: StackHealthActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val health = loaded.content.health
    val context = LocalContext.current
    val times = timeText(zone)
    val report = remember(health) { health.report() }
    val text = remember(context, times, loaded.time) { HealthText(context, times, loaded.time.readAt) }
    val services =
        remember(report, text) {
            val facts = ServiceFacts(health, FactWriter(report.problems, text))
            report.services.map { ServiceContent(it, facts.factsOf(it.service)) }
        }
    val cardGap = MaterialTheme.spacing.cardGap
    RefreshBox(
        isRefreshing = loaded.isRefreshing,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
    ) {
        val grid = rememberLazyStaggeredGridState()
        LazyVerticalStaggeredGrid(
            state = grid,
            columns = StaggeredGridCells.Adaptive(CARD_WIDTH),
            contentPadding = screenPadding(insets),
            horizontalArrangement = Arrangement.spacedBy(cardGap),
            verticalItemSpacing = cardGap,
            modifier = Modifier.belowBar(grid).fillMaxSize(),
        ) {
            item(key = "summary", span = StaggeredGridItemSpan.FullLine) {
                HealthSummary(
                    report = report,
                    isRefreshing = loaded.isRefreshing,
                    actions = actions,
                )
            }
            items(items = services, key = { it.report.service }) { content ->
                ServiceCard(content = content, actions = actions, modifier = Modifier.itemMotion(this))
            }
        }
    }
}

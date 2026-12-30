package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.listing.markedRowColors
import org.dr460nf1r3.dragoneye.feature.query.listing.text
import java.time.temporal.ChronoUnit
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val SHORT_LINES = 3
private const val HALF_TURN = 180f

/** A tap opens the labels and the whole address and error in the row. */
@Composable
internal fun TargetRow(
    target: ScrapeTarget,
    time: ShownTime,
    shapes: ListItemShapes,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val turn by animateFloatAsState(
        targetValue = if (isExpanded) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "arrow of a target",
    )
    val state = stringResource(if (isExpanded) R.string.targets_expanded else R.string.targets_collapsed)
    ListRow(
        onClick = onToggle,
        shapes = shapes,
        colors = markedRowColors(target.health.mark),
        leadingContent = {
            StatusMark(target.health.mark, contentDescription = stringResource(target.health.label))
        },
        trailingContent = {
            Icon(
                painter = painterResource(Icons.drawable.ui_expand),
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = turn },
            )
        },
        supportingContent = { TargetDetails(target, time, isExpanded) },
        modifier = modifier.semantics { stateDescription = state },
    ) {
        Text(target.labels["instance"] ?: target.url, style = MaterialTheme.typography.titleMediumEmphasized)
    }
}

@Composable
private fun TargetDetails(
    target: ScrapeTarget,
    time: ShownTime,
    isExpanded: Boolean,
) {
    val lines = if (isExpanded) Int.MAX_VALUE else SHORT_LINES
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
        target.lastError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(target.url, maxLines = lines, overflow = TextOverflow.Ellipsis)
        Text(target.scrapeText(time))
        if (isExpanded) {
            Fact(
                name = stringResource(R.string.targets_interval),
                value = target.interval,
                nameColor = LocalContentColor.current,
            )
            LabelChips(Labels(target.labels), Modifier.padding(top = MaterialTheme.spacing.lineGap))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun ScrapeTarget.scrapeText(time: ShownTime): String =
    lastScrape?.let { last ->
        stringResource(
            R.string.targets_scraped,
            time.age(last, AgePosition.INSIDE, ChronoUnit.SECONDS),
            scrapeDuration.text(),
        )
    }
        ?: stringResource(R.string.targets_not_scraped)

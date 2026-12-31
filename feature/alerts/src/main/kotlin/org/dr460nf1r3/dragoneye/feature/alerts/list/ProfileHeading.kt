package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.theme.profileTitle
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertNotice
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

private const val NAME_LINES = 2

/** The name of a profile above its groups. A tap leads to the page that can solve what the profile does not have. */
@Composable
internal fun ProfileHeading(
    part: AlertPart,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLinked = part.state.isSignedOut || part.state == AlertFeed.State.NoAlertmanager
    val label = stringResource(if (part.state.isSignedOut) R.string.alerts_sign_in else R.string.alerts_open_profile)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier =
            modifier
                .fillMaxWidth()
                .headingItem(isFirst = false)
                .then(if (isLinked) Modifier.link(label, onOpen) else Modifier)
                .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(
            text = part.profile.name,
            style = MaterialTheme.typography.profileTitle,
            maxLines = NAME_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
        )
        part.status()?.let { status ->
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = if (part.state.isSignedOut) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

private fun Modifier.link(
    label: String,
    onOpen: () -> Unit,
): Modifier = clickable(onClickLabel = label, onClick = onOpen).minimumInteractiveComponentSize()

/** Why the alerts of the profile are missing or old. The heading already says that somebody must sign in. */
internal val AlertPart.hasNotice: Boolean
    get() =
        when (state) {
            is AlertFeed.State.Failed -> !state.isSignedOut
            is AlertFeed.State.Loaded -> state.problem != null
            AlertFeed.State.Loading, AlertFeed.State.NoAlertmanager, AlertFeed.State.NoProfile -> false
        }

@Composable
internal fun ProfileNotice(
    state: AlertFeed.State,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state is AlertFeed.State.Failed) {
        ErrorCard(error = state.error, onRetry = onRefresh, onSignIn = onSignIn, modifier = modifier)
    } else if (state is AlertFeed.State.Loaded) {
        AlertNotice(loaded = state, onRefresh = onRefresh, onSignIn = onSignIn, modifier = modifier)
    }
}

private val AlertFeed.State.isSignedOut: Boolean
    get() = this is AlertFeed.State.Failed && error == StackError.SignedOut

@Composable
@ReadOnlyComposable
private fun AlertPart.status(): String? =
    when (state) {
        AlertFeed.State.Loading -> stringResource(R.string.alerts_loading)
        AlertFeed.State.NoAlertmanager -> stringResource(R.string.alerts_no_alertmanager)
        AlertFeed.State.NoProfile -> null
        is AlertFeed.State.Failed -> if (state.isSignedOut) stringResource(R.string.alerts_signed_out) else null
        is AlertFeed.State.Loaded -> shownCount(total = state.alerts.size)
    }

@Composable
@ReadOnlyComposable
private fun AlertPart.shownCount(total: Int): String {
    val shown = groups.sumOf { it.alerts.size }
    return when {
        total == 0 -> stringResource(R.string.alerts_none)
        shown == 0 -> stringResource(R.string.alerts_no_match)
        else -> pluralStringResource(id = R.plurals.alerts_count, count = shown, shown)
    }
}

package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipLabel
import org.dr460nf1r3.dragoneye.core.ui.layout.MaxChipWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.core.look.R as Look
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * The icon at the start tells if a link leaves the app, and a link that the app does not open says so. A variable has a
 * filled chip, so the two rows differ.
 */
@Composable
internal fun LinkChips(
    links: StableList<ResolvedLink>,
    onOpen: (ResolvedLink) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ScrollingChipRow(modifier, contentPadding) {
        items(links) { link ->
            AssistChip(
                onClick = { onOpen(link) },
                enabled = link.target !is ResolvedLink.Target.Refused,
                label = { ChipLabel(link.chipName()) },
                leadingIcon = {
                    LinkIcon(link)
                },
                trailingIcon =
                    if (link.target is ResolvedLink.Target.Dashboards) {
                        { Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null) }
                    } else {
                        null
                    },
                modifier = Modifier.widthIn(max = MaxChipWidth),
            )
        }
    }
}

/** Tells if the [link] leaves the app. */
@Composable
internal fun LinkIcon(
    link: ResolvedLink,
    modifier: Modifier = Modifier,
) {
    when (link.target) {
        is ResolvedLink.Target.Browser -> {
            Icon(
                painter = painterResource(Icons.drawable.ui_browser),
                contentDescription = stringResource(R.string.dashboards_link_browser),
                modifier = modifier,
            )
        }

        is ResolvedLink.Target.OneDashboard,
        is ResolvedLink.Target.Dashboards,
        -> {
            Icon(painterResource(Icons.drawable.ui_dashboard), contentDescription = null, modifier = modifier)
        }

        is ResolvedLink.Target.Refused -> {
            Icon(painterResource(Look.drawable.look_info), contentDescription = null, modifier = modifier)
        }
    }
}

@Composable
private fun ResolvedLink.chipName(): String =
    if (target is ResolvedLink.Target.Refused) {
        stringResource(R.string.dashboards_link_refused, name())
    } else {
        name()
    }

@Composable
internal fun ResolvedLink.name(): String = title.ifBlank { stringResource(R.string.dashboards_title) }

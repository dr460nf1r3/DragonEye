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
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChipLabel
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChipRow
import org.dr460nf1r3.dragoneye.feature.dashboards.component.MAX_CHIP_WIDTH
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState

/** The icon at the start tells if a link leaves the app. A variable has a filled chip, so the two rows differ. */
@Composable
internal fun LinkChips(
    state: DashboardState.Content,
    onOpen: (ResolvedLink) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ChipRow(contentPadding, modifier) {
        items(state.links) { link ->
            AssistChip(
                onClick = { onOpen(link) },
                label = { ChipLabel(link.name()) },
                leadingIcon = {
                    if (link.target is ResolvedLink.Target.Browser) {
                        Icon(
                            painter = painterResource(R.drawable.dashboards_browser),
                            contentDescription = stringResource(R.string.dashboards_link_browser),
                        )
                    } else {
                        Icon(painterResource(R.drawable.dashboards_dashboard), contentDescription = null)
                    }
                },
                trailingIcon =
                    if (link.target is ResolvedLink.Target.Dashboards) {
                        { Icon(painterResource(R.drawable.dashboards_expand), contentDescription = null) }
                    } else {
                        null
                    },
                modifier = Modifier.widthIn(max = MAX_CHIP_WIDTH),
            )
        }
    }
}

@Composable
internal fun ResolvedLink.name(): String = title.ifBlank { stringResource(R.string.dashboards_title) }

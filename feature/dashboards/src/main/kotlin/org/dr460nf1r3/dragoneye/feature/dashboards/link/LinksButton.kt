package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.chart.panel.icon
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * Opens the list of the [links]. A single link has its name on the button and opens without the list, unless the app
 * does not open it. The list then has the reason.
 */
@Composable
internal fun LinksButton(
    links: StableList<ResolvedLink>,
    onOpen: (ResolvedLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val single = links.singleOrNull()?.takeUnless { it.target is ResolvedLink.Target.Refused }
    val hasChoice = single == null || single.target is ResolvedLink.Target.Dashboards
    OtherButton(
        text = single?.name() ?: stringResource(R.string.dashboards_links),
        onClick = { if (single == null) isOpen = true else onOpen(single) },
        modifier = modifier.heightIn(min = ConnectedButtonHeight),
        icon = single?.run { target.icon } ?: Icons.drawable.ui_dashboard,
        iconDescription = single?.iconDescription(),
        hasMenu = hasChoice,
        isOneLine = true,
    )
    if (isOpen) {
        LinksSheet(
            links = links,
            onOpen = { link ->
                isOpen = false
                onOpen(link)
            },
            onDismiss = { isOpen = false },
        )
    }
}

@Composable
internal fun LinksSheet(
    links: StableList<ResolvedLink>,
    onOpen: (ResolvedLink) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose ->
        ChoicePage(title = stringResource(R.string.dashboards_links), onClose = onClose) { LinkRows(links, onOpen) }
    }
}

@PreviewLightDark
@Composable
private fun LinksButtonPreview() {
    val link = ResolvedLink("Runbook", ResolvedLink.Target.Browser("https://docs.example"))
    DragonEyeTheme(isMotionRemoved = false) { LinksButton(StableList(listOf(link, link)), onOpen = {}) }
}

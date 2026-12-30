package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The links of a value that the user touched. */
@Composable
internal fun PointSheet(
    value: PointedValue,
    onOpen: (ResolvedLink) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose ->
        PointChoice(value, onOpen, onClose)
    }
}

@Composable
internal fun PointChoice(
    value: PointedValue,
    onOpen: (ResolvedLink) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        if (value.name.isBlank()) {
            value.text
        } else {
            stringResource(Icons.string.ui_name_and_value, value.name, value.text)
        }
    ChoicePage(title = title, onClose = onClose, modifier = modifier) { LinkRows(StableList(value.links), onOpen) }
}

@PreviewLightDark
@Composable
private fun PointChoicePreview() {
    val link = ResolvedLink("Host", ResolvedLink.Target.OneDashboard("host", DashboardStart()))
    DragonEyeTheme(isMotionRemoved = false) {
        PointChoice(PointedValue(name = "web-1", text = "50%", links = listOf(link)), onOpen = {}, onClose = {})
    }
}

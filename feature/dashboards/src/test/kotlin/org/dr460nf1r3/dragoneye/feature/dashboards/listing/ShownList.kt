package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC

/** A list panel with the height of one on a dashboard. */
@Composable
internal fun ShownList(
    items: PanelItems?,
    content: PanelContent.Listing,
    onAction: (ListingAction) -> Unit,
    isLarge: Boolean = false,
) {
    DragonEyeTheme(isMotionRemoved = true) {
        ListingPanel(
            content = content,
            answer = answer(items),
            zone = UTC,
            isLarge = isLarge,
            onAction = onAction,
            modifier = Modifier.height(400.dp),
        )
    }
}

package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.ZoneId

private val BUTTONS_WIDTH = 480.dp

/** The two lists next to each other, or with [isWide] false only the [shown] one below the buttons that change it. */
@Composable
internal fun QueryLists(
    state: QueryLogState.Content,
    zone: ZoneId,
    shown: ShownList,
    isWide: Boolean,
    insets: PaddingValues,
    actions: QueryLogActions,
    modifier: Modifier = Modifier,
) {
    val scrolls = ShownList.entries.associateWith { rememberLazyListState() }
    val spacing = MaterialTheme.spacing
    val direction = LocalLayoutDirection.current
    val margins = screenPadding(insets)
    val outer =
        modifier.padding(
            start = margins.calculateStartPadding(direction),
            top = insets.calculateTopPadding() + spacing.contentTop,
            end = margins.calculateEndPadding(direction),
        )
    val content: @Composable (ShownList) -> Unit = { list ->
        QueryList(
            state = state,
            list = list,
            zone = zone,
            scroll = scrolls.getValue(list),
            bottom = margins.calculateBottomPadding(),
            actions = actions,
        )
    }
    if (isWide) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap), modifier = outer) {
            ShownList.entries.forEach { list ->
                Column(Modifier.weight(1f)) {
                    SectionHeading(stringResource(list.title))
                    content(list)
                }
            }
        }
    } else {
        Column(outer) {
            ConnectedChoice(
                options = ShownList.entries,
                chosen = shown,
                onChoose = actions.onShow,
                modifier = Modifier.widthIn(max = BUTTONS_WIDTH),
                isFilled = true,
            ) { list -> stringResource(list.title) }
            content(shown)
        }
    }
}

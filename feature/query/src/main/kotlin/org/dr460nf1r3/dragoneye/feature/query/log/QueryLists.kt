package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.ZoneId

private val BUTTONS_WIDTH = 480.dp

/** The two lists next to each other, or with [isWide] false only the [shown] one below the buttons that change it. */
@Composable
internal fun QueryLists(
    state: QueryLogState.Content,
    zone: ZoneId,
    shown: ShownList,
    isWide: Boolean,
    bottom: Dp,
    actions: QueryLogActions,
    modifier: Modifier = Modifier,
) {
    val scrolls = ShownList.entries.associateWith { rememberLazyListState() }
    val content: @Composable (ShownList) -> Unit = { list ->
        QueryList(
            state = state,
            list = list,
            zone = zone,
            scroll = scrolls.getValue(list),
            bottom = bottom,
            actions = actions,
        )
    }
    if (isWide) {
        Row(modifier) {
            ShownList.entries.forEach { list ->
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(list.title),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).semantics { heading() },
                    )
                    content(list)
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
            ListButtons(
                shown = shown,
                onShow = actions.onShow,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
            )
            content(shown)
        }
    }
}

@Composable
private fun ListButtons(
    shown: ShownList,
    onShow: (ShownList) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier.widthIn(max = BUTTONS_WIDTH),
    ) {
        ShownList.entries.forEach { list ->
            ToggleButton(
                checked = list == shown,
                onCheckedChange = { onShow(list) },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes =
                    when (list) {
                        ShownList.PAST -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        ShownList.SAVED -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    },
            ) {
                Text(stringResource(list.title))
            }
        }
    }
}

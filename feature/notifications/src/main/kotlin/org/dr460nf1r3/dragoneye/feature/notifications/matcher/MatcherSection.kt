package org.dr460nf1r3.dragoneye.feature.notifications.matcher

import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** The matchers of the user, and below them the [limits] of the operator of the relay, which the user cannot change. */
@Composable
internal fun MatcherSection(
    matchers: Matchers,
    limits: AlertScope?,
    onChange: (List<LabelMatcher>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.notifications_matchers), modifier) {
        val isEmpty = matchers.items.isEmpty()
        val hint = if (isEmpty) R.string.notifications_matchers_add else R.string.notifications_matchers_hint
        SegmentedListItem(
            onClick = { isOpen = true },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            colors = rowColors(),
            supportingContent = { Text(stringResource(hint)) },
        ) {
            val none = stringResource(R.string.notifications_matchers_none)
            Text(if (isEmpty) none else matchers.items.joinToString(separator = "\n"))
        }
        limits?.takeIf(AlertScope::isLimited)?.let { Text(it.words(), style = MaterialTheme.typography.bodyMedium) }
    }
    if (isOpen) {
        MatcherSheet(
            matchers = matchers,
            onSave = { changed ->
                isOpen = false
                onChange(changed)
            },
            onClose = { isOpen = false },
        )
    }
}

@Composable
@ReadOnlyComposable
private fun AlertScope.words(): String {
    val or = stringResource(R.string.notifications_limits_or)
    return if (alternatives.isEmpty()) {
        stringResource(R.string.notifications_limits_nothing)
    } else {
        stringResource(R.string.notifications_limits) + "\n" +
            alternatives.joinToString(separator = "\n$or ") { it.joinToString() }
    }
}

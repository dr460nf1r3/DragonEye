package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val EMPTY_SHARE = 0.6f

/** The search field with the chips of [content] below it, which wrap because a large font needs more than one row. */
@Composable
internal fun FilterBar(
    text: TextFieldState,
    @StringRes hint: Int,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val search by rememberUpdatedState(onSearch)
    LaunchedEffect(text) { snapshotFlow { text.text.toString() }.collect { search(it) } }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        OutlinedTextField(
            state = text,
            shape = CircleShape,
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(stringResource(hint)) },
            leadingIcon = { Icon(painterResource(Icons.drawable.ui_search), contentDescription = null) },
            trailingIcon = { if (text.text.isNotEmpty()) ClearSearch(text) },
            modifier = Modifier.fillMaxWidth(),
        )
        ChipRow { content() }
    }
}

@Composable
private fun ClearSearch(text: TextFieldState) {
    IconButton(onClick = text::clearText) {
        Icon(painterResource(Icons.drawable.ui_clear), stringResource(R.string.listing_clear_search))
    }
}

/** A state and how many items have it. The mark is the same as in the rows. */
@Composable
internal fun CountChip(
    @StringRes state: Int,
    count: Int,
    mark: Severity,
    isChosen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = isChosen,
        onClick = onToggle,
        shape = CircleShape,
        label = { Text(stringResource(R.string.listing_chip, stringResource(state), count)) },
        leadingIcon = {
            if (isChosen) {
                ChosenIcon()
            } else {
                StatusMark(mark, contentDescription = null, size = FilterChipDefaults.IconSize)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun ChosenIcon(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(Icons.drawable.ui_done),
        contentDescription = null,
        modifier = modifier.size(FilterChipDefaults.IconSize),
    )
}

/** The filter hides everything. */
@Composable
internal fun LazyItemScope.NoMatch(
    @StringRes title: Int,
    @StringRes explanation: Int,
    onClear: () -> Unit,
) {
    EmptyState(
        title = stringResource(title),
        explanation = stringResource(explanation),
        modifier = Modifier.fillParentMaxHeight(EMPTY_SHARE),
    ) {
        Button(onClick = onClear) { Text(stringResource(R.string.listing_clear_filter)) }
    }
}

package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.KeptNotice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.ZoneId

// The last buttons stay above the button for a new silence.

@Composable
internal fun SilenceSections(
    state: SilenceListState.Content,
    zone: ZoneId,
    actions: SilenceListActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val list = rememberLazyListState()
    StayAtTop(list, firstKey = if (state.problem == null) state.sections.firstOrNull()?.state else "problem")
    RefreshList(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
        state = list,
        buttonHeight = AddButtonHeight,
    ) {
        state.problem?.let { problem ->
            item(key = "problem") {
                KeptNotice(
                    error = problem,
                    readAt = state.time.readAt,
                    onRetry = actions.onRefresh,
                    onSignIn = actions.common.onSignIn,
                )
            }
        }
        if (state.sections.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.silences_empty),
                    explanation = stringResource(R.string.silences_empty_hint),
                    modifier = Modifier.fillParentMaxHeight(EMPTY_SHARE),
                )
            }
        }
        state.sections.forEachIndexed { position, section ->
            item(key = section.state) {
                val isFirst = position == 0 && state.problem == null
                SectionHeading(stringResource(section.state.title), Modifier.headingItem(isFirst))
            }
            itemsIndexed(section.silences, key = { _, silence -> silence.id.value }) { index, silence ->
                SilenceCard(
                    silence = silence,
                    isEndAssumed = silence.id in state.assumedEnds,
                    zone = zone,
                    onOpen = { actions.onOpen(silence) },
                    onExtend = { actions.onExtend(silence, it) },
                    onExpire = { actions.onExpire(silence) },
                    modifier = Modifier.itemMotion(this).gapAbove(index, spacing.cardGap),
                )
            }
        }
    }
}

private const val EMPTY_SHARE = 0.8f

@get:StringRes
private val SilenceState.title: Int
    get() =
        when (this) {
            SilenceState.ACTIVE -> R.string.silences_active
            SilenceState.PENDING -> R.string.silences_pending
            SilenceState.EXPIRED -> R.string.silences_expired
        }

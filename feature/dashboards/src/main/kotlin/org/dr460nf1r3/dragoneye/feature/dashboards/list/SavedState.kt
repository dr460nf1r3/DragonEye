package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.Instant

/** What the phone has of a dashboard that the stack cannot give at the moment. */
@Immutable
internal sealed interface SavedState {
    data object Missing : SavedState

    data class At(
        val time: Instant,
    ) : SavedState
}

/** Null while the stack answers. */
internal fun DashboardListState.Content.savedStateOf(uid: String): SavedState? =
    saved?.let { if (uid in it) SavedState.At(it.getValue(uid)) else SavedState.Missing }

@Composable
internal fun SavedText(state: SavedState) {
    when (state) {
        is SavedState.At -> {
            DataAge(DataTime(state.time, isOutdated = true), isShort = true, maxLines = 1)
        }

        SavedState.Missing -> {
            Text(stringResource(R.string.dashboards_not_saved_short), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

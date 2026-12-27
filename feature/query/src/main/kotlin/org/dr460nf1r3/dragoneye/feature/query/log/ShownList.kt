package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.feature.query.R

internal enum class ShownList(
    @param:StringRes val title: Int,
    @param:StringRes val empty: Int,
    @param:StringRes val emptyHint: Int,
) {
    PAST(R.string.query_log_past, R.string.query_log_no_past, R.string.query_log_no_past_hint),
    SAVED(R.string.query_log_saved, R.string.query_log_no_saved, R.string.query_log_no_saved_hint),
}

internal fun QueryLogState.Content.queries(list: ShownList): List<LoggedQuery> =
    when (list) {
        ShownList.PAST -> past
        ShownList.SAVED -> saved
    }

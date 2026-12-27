package org.dr460nf1r3.dragoneye.feature.dashboards.component

import android.text.format.DateUtils
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge

/** For example "20 minutes ago", in the language of the phone. */
internal fun SnapshotAge.text(): String =
    DateUtils
        .getRelativeTimeSpanString(takenAt.toEpochMilli(), now.toEpochMilli(), DateUtils.MINUTE_IN_MILLIS)
        .toString()

package org.dr460nf1r3.dragoneye.feature.history.timeline

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Writes the times and the states of the entries. The [now] is the time of the answer. */
internal class EntryText(
    private val resources: Resources,
    private val times: TimeText,
    private val zone: ZoneId,
    private val now: Instant,
) {
    /** The end has its date if it is on another day than the start. */
    fun times(entry: HistoryEntry): String {
        val start = entry.occurrence.startedAt
        return when (val ending = entry.ending) {
            is Ending.Resolved -> {
                val end = if (start.date() == ending.at.date()) times.clock(ending.at) else times.moment(ending.at)
                resources.getString(R.string.history_from_to, times.clock(start), end)
            }

            Ending.Firing, Ending.Missed, Ending.Unchecked -> {
                times.clock(start)
            }
        }
    }

    fun state(entry: HistoryEntry): String {
        val duration = entry.durationAt(now)?.let { times.duration(it) }
        return when (entry.ending) {
            is Ending.Resolved -> resources.getString(R.string.history_resolved, duration)
            Ending.Firing -> resources.getString(R.string.history_firing, duration)
            Ending.Missed -> resources.getString(R.string.history_missed)
            Ending.Unchecked -> resources.getString(R.string.history_unchecked)
        }
    }

    fun day(date: LocalDate): String =
        when (date) {
            now.date() -> resources.getString(R.string.history_today)
            now.date().minusDays(1) -> resources.getString(R.string.history_yesterday)
            else -> times.longDate(date)
        }

    fun moment(time: Instant): String = times.moment(time)

    private fun Instant.date(): LocalDate = atZone(zone).toLocalDate()
}

@Composable
@ReadOnlyComposable
internal fun entryText(
    zone: ZoneId,
    now: Instant,
): EntryText = EntryText(resources = LocalResources.current, times = timeText(zone), zone = zone, now = now)

package org.dr460nf1r3.dragoneye.surface.text

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.dr460nf1r3.dragoneye.surface.R
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** The words of the surfaces. An old value always has its time next to it. */
internal class SurfaceText
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val clock: Clock,
    ) {
        /** One line that is also correct when Android cuts its end. */
        fun tile(content: SurfaceContent<AlertCounts>): String =
            when (content) {
                is SurfaceContent.Current -> {
                    firing(content.value)
                }

                is SurfaceContent.Stale -> {
                    context.getString(R.string.surface_stale, time(content.readAt), firing(content.value))
                }

                is SurfaceContent.Missing -> {
                    reason(content.reason)
                }
            }

        fun firing(counts: AlertCounts): String = quantity(words = R.plurals.surface_firing_count, count = counts.total)

        fun count(
            severity: AlertSeverity,
            count: Int,
        ): String = quantity(words = severity.label, count = count)

        fun more(count: Int): String = quantity(words = R.plurals.surface_more, count = count)

        /** For a line that has a value and a name of any length. */
        fun hidden(count: Int): String = context.getString(R.string.surface_hidden, count)

        /** When the value was read, and why it is old if it is. */
        fun age(content: SurfaceContent<*>): String? =
            when (content) {
                is SurfaceContent.Current -> {
                    context.getString(R.string.surface_read_at, time(content.readAt))
                }

                is SurfaceContent.Stale -> {
                    context.getString(R.string.surface_stale, time(content.readAt), problem(content.problem))
                }

                is SurfaceContent.Missing -> {
                    null
                }
            }

        /** For a widget without space for the reason. */
        fun shortAge(content: SurfaceContent.Stale<*>): String =
            context.getString(R.string.surface_stale_short, time(content.readAt))

        fun reason(reason: SurfaceContent.Reason): String = context.getString(reason.text)

        private fun quantity(
            @PluralsRes words: Int,
            count: Int,
        ): String = context.resources.getQuantityString(words, count, count)

        private fun problem(problem: ReadProblem?): String =
            if (problem == null) {
                context.getString(R.string.surface_not_refreshed)
            } else {
                reason(SurfaceContent.Reason.valueOf(problem.name))
            }

        // Outside of the app there is no composition that has the clock of the phone.
        private fun time(instant: Instant): String {
            val is24Hour = DateFormat.is24HourFormat(context)
            val text = TimeText(resources = context.resources, zone = ZoneId.systemDefault(), is24Hour = is24Hour)
            return text.nearMoment(instant, now = clock.instant())
        }
    }

@get:PluralsRes
internal val AlertSeverity.label: Int
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> R.plurals.surface_critical
            AlertSeverity.WARNING -> R.plurals.surface_warning
            AlertSeverity.INFO -> R.plurals.surface_info
            AlertSeverity.OTHER -> R.plurals.surface_other
        }

@get:StringRes
internal val SurfaceContent.Reason.text: Int
    get() =
        when (this) {
            SurfaceContent.Reason.NOT_CHOSEN -> R.string.surface_not_chosen
            SurfaceContent.Reason.NO_PROFILE -> R.string.surface_no_profile
            SurfaceContent.Reason.NO_ALERTMANAGER -> R.string.surface_no_alertmanager
            SurfaceContent.Reason.LOCKED -> R.string.surface_locked
            SurfaceContent.Reason.WAITING -> R.string.surface_waiting
            SurfaceContent.Reason.SIGNED_OUT -> R.string.surface_signed_out
            SurfaceContent.Reason.UNREACHABLE -> R.string.surface_unreachable
            SurfaceContent.Reason.GONE -> R.string.surface_gone
            SurfaceContent.Reason.CONFIDENTIAL -> R.string.surface_confidential
            SurfaceContent.Reason.UNSUPPORTED -> R.string.surface_unsupported
            SurfaceContent.Reason.FAILED -> R.string.surface_failed
        }

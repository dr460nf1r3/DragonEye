package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Month

/** What a time range such as `now/w` or `now/fy` depends on. */
@Serializable
public data class DashboardCalendar(
    val fiscalYearStart: Month = Month.JANUARY,
    /** Null means the first day of the week in the language of the phone. */
    val weekStart: DayOfWeek? = null,
)

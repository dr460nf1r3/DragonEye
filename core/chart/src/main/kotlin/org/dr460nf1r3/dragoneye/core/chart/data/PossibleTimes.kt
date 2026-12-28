package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

// The first and the last time that a date of JavaScript can have.
private val DATES = -8_640_000_000_000_000..8_640_000_000_000_000

/** A browser has no date for a time outside of these, and a sum with it would leave the whole numbers. */
internal fun Frame.withPossibleTimes(): Frame =
    if (fields.all { field -> (field.column as? Column.Times)?.epochMilliseconds.orEmpty().all(::isPossible) }) {
        this
    } else {
        copy(
            fields =
                fields.map { field ->
                    val times =
                        (field.column as? Column.Times)?.run {
                            epochMilliseconds.map { it.takeIf(::isPossible) }
                        }
                    if (times == null) field else field.copy(column = Column.Times(times))
                },
        )
    }

private fun isPossible(time: Long?): Boolean = time == null || time in DATES

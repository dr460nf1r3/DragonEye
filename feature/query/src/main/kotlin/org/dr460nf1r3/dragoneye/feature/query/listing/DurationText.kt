package org.dr460nf1r3.dragoneye.feature.query.listing

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

private val SHORT = 10.milliseconds

/** The notation of Prometheus, for example "5.4ms" or "1h 30m". The shorter a time is, the more digits it needs. */
internal fun Duration.text(): String =
    when {
        this == Duration.ZERO -> toString()
        this < 1.milliseconds -> toString(DurationUnit.MILLISECONDS, decimals = 2)
        this < SHORT -> toString(DurationUnit.MILLISECONDS, decimals = 1)
        else -> inWholeMilliseconds.milliseconds.toString()
    }

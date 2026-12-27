package org.dr460nf1r3.dragoneye.core.dashboard.time

import kotlin.math.abs

private const val TENS = 10
private const val HUNDREDS = 100
private val TEENS = 11L..13L
private val ORDINAL_SUFFIXES = mapOf(1L to "st", 2L to "nd", 3L to "rd")

/** The end of an English ordinal number, for example `nd` for 2. */
public fun ordinalSuffix(value: Long): String =
    ORDINAL_SUFFIXES[abs(value) % TENS]?.takeUnless { abs(value) % HUNDREDS in TEENS } ?: "th"

package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.kept.LARGEST_ENTRY
import java.time.Duration

private const val MEBIBYTE = 1024 * 1024
private const val LARGEST_TOTAL = 64L * MEBIBYTE
private const val OLDEST_DAYS = 30L

/** How much the phone keeps. The sizes are in bytes. */
internal data class KeptLimits(
    val entry: Int = LARGEST_ENTRY,
    /** All files together. */
    val total: Long = LARGEST_TOTAL,
    val age: Duration = Duration.ofDays(OLDEST_DAYS),
)

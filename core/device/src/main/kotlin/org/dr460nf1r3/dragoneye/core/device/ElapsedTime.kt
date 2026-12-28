package org.dr460nf1r3.dragoneye.core.device

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/** Also counts while the phone sleeps, which the monotonic time source of Kotlin does not. */
internal object ElapsedTime : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtimeNanos()
}

package org.dr460nf1r3.dragoneye.core.diagram

import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

private const val RUNS = 5

/** What the thread of a test used. Another program on the same machine changes the wall time, but not this. */
internal object ThreadCost {
    private val threads =
        Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
    private val type = Class.forName("com.sun.management.ThreadMXBean")
    private val allocatedBytes = type.getMethod("getCurrentThreadAllocatedBytes")
    private val cpuTime = type.getMethod("getCurrentThreadCpuTime")

    fun bytesOf(work: () -> Unit): Long {
        val before = allocatedBytes.invoke(threads) as Long
        work()
        return allocatedBytes.invoke(threads) as Long - before
    }

    /** The best of some runs, because the first ones run before the compiler of the machine is ready. */
    fun timeOf(work: () -> Unit): Duration =
        List(RUNS) {
            val before = cpuTime.invoke(threads) as Long
            work()
            (cpuTime.invoke(threads) as Long - before).nanoseconds
        }.min()
}

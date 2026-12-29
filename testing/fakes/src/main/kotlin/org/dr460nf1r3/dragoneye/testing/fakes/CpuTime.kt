package org.dr460nf1r3.dragoneye.testing.fakes

import java.lang.management.ManagementFactory
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * The time that this thread calculates in the [block]. The time of a clock also has the other modules in it, because
 * Gradle tests several modules at the same time.
 */
@OptIn(ExperimentalContracts::class)
fun cpuTimeOf(block: () -> Unit): Duration {
    contract { callsInPlace(block, InvocationKind.EXACTLY_ONCE) }
    val threads = ManagementFactory.getThreadMXBean()
    val start = threads.currentThreadCpuTime
    block()
    return (threads.currentThreadCpuTime - start).nanoseconds
}

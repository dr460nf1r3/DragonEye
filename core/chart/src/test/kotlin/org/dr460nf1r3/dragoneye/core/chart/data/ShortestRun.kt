package org.dr460nf1r3.dragoneye.core.chart.data

private const val RUNS = 5

/** The milliseconds of the fastest run, because other work on the computer only makes a run slower. */
internal fun shortestRun(block: () -> Unit): Long =
    List(RUNS) {
        val start = System.nanoTime()
        block()
        System.nanoTime() - start
    }.min() / 1_000_000

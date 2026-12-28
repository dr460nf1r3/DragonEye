package org.dr460nf1r3.dragoneye.core.chart

import kotlinx.coroutines.asCoroutineDispatcher
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import java.util.concurrent.Executor

/** Each calculation is ready before the next frame, so a test does not wait for another thread. */
internal fun immediateThreads(): CalculationThreads =
    CalculationThreads(Executor(Runnable::run).asCoroutineDispatcher())

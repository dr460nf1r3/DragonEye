package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.stopped
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** How the work for one panel runs, so that it cannot stop the app or the other panels. */
internal class PanelWork
    @Inject
    constructor(
        private val threads: CalculationThreads,
        private val logger: Logger,
    ) {
        /** An error of the [work] is a failure of its panel, and the log gets the type of it without the data. */
        suspend fun <T> guarded(work: suspend () -> Outcome<T>): Outcome<T> =
            try {
                work()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (expected: Throwable) {
                logger.stopped("the result of a panel", expected)
                Outcome.Failure(StackError.CalculationFailed)
            }

        suspend fun <T> stoppable(work: () -> T): T = threads.stoppable(work)
    }
